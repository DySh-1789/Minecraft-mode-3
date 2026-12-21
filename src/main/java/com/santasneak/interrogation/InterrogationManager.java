package com.santasneak.interrogation;

import com.santasneak.compat.voicechat.VoicechatBridge;
import com.santasneak.config.ModConfig;
import com.santasneak.game.PenaltyManager;
import com.santasneak.game.ShiftManager;
import com.santasneak.network.ModPackets;
import com.santasneak.registry.ModItems;
import com.santasneak.registry.ModSounds;
import com.santasneak.stealth.StealthManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class InterrogationManager {
    private static final Map<UUID, InterrogationSession> ACTIVE_SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Deque<String>> EXCUSE_HISTORY = new ConcurrentHashMap<>();
    private static final CompositeExcuseEvaluator EVALUATOR = new CompositeExcuseEvaluator();
    private static final Random RANDOM = new Random();

    private static final ExecutorService ASYNC_POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "santasneak-excuse-worker");
        t.setDaemon(true);
        return t;
    });

    private static final String[] RU_QUESTIONS = {
            "Эй! Кто ты такой и зачем залез в мой дом ночью?!",
            "Стой! Что ты делаешь у моей ёлки посреди ночи?!",
            "А ну-ка объяснись! Как ты попал сюда?! Неужели вор?!"
    };
    private static final String[] EN_QUESTIONS = {
            "Hey! Who are you and what are you doing in my house at night?!",
            "Freeze! Why are you sneaking near my tree at midnight?!",
            "Explain yourself right now! Are you a burglar?!"
    };

    public static boolean isInInterrogation(UUID playerId) {
        return ACTIVE_SESSIONS.containsKey(playerId);
    }

    public static boolean isVillagerInterrogating(UUID villagerId) {
        for (InterrogationSession s : ACTIVE_SESSIONS.values()) {
            if (s.getVillagerId().equals(villagerId)) {
                return true;
            }
        }
        return false;
    }

    public static void startInterrogation(ServerWorld world, ServerPlayerEntity player, VillagerEntity villager) {
        if (ACTIVE_SESSIONS.containsKey(player.getUuid())) {
            return;
        }
        ModConfig cfg = ModConfig.get();
        boolean ru = cfg.isRussian();

        String residentName = villager.hasCustomName()
                ? villager.getCustomName().getString()
                : (ru ? "Хозяин дома" : "Homeowner");
        String question = ru ? RU_QUESTIONS[RANDOM.nextInt(RU_QUESTIONS.length)]
                : EN_QUESTIONS[RANDOM.nextInt(EN_QUESTIONS.length)];

        int durationTicks = cfg.interrogationDurationSeconds * 20;
        InterrogationSession session = new InterrogationSession(
                player.getUuid(), villager.getUuid(), residentName, question, durationTicks);
        ACTIVE_SESSIONS.put(player.getUuid(), session);

        ShiftManager.getShift(player.getUuid()).ifPresent(s -> s.incrementCaught());

        if (villager.isSleeping()) {
            villager.wakeUp();
        }
        villager.getLookControl().lookAt(player, 40.0f, 40.0f);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, durationTicks + 40, 2, false, false));

        world.playSound(null, player.getBlockPos(), ModSounds.CAUGHT_ALARM, SoundCategory.HOSTILE, 1.0f, 1.0f);

        String voiceHint = VoicechatBridge.buildVoiceHint(player.getUuid(), ru);
        ModPackets.sendInterrogationStart(
                player,
                residentName,
                question,
                cfg.interrogationDurationSeconds,
                false,
                ModItems.countSantaArmorPieces(player),
                ModItems.isHoldingGift(player),
                ShiftManager.hasGiftDeliveredNear(player, villager.getBlockPos()),
                EVALUATOR.activeProviderLabel(),
                voiceHint
        );

        player.sendMessage(Text.literal(ru
                ? "§c§l[" + residentName + "] §f" + question + "\n§eОправдайтесь в чате §7или §bговорите в Simple Voice Chat§7! (" + cfg.interrogationDurationSeconds + " сек)"
                : "§c§l[" + residentName + "] §f" + question + "\n§eReply in chat §7or §bspeak via Simple Voice Chat§7! (" + cfg.interrogationDurationSeconds + "s)"), false);
    }

    public static void tick(MinecraftServer server) {
        List<UUID> toTimeout = new ArrayList<>();
        List<UUID> toEscape = new ArrayList<>();

        for (InterrogationSession session : ACTIVE_SESSIONS.values()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(session.getPlayerId());
            if (player == null) {
                toTimeout.add(session.getPlayerId());
                continue;
            }
            ServerWorld world = player.getServerWorld();
            Entity entity = world.getEntity(session.getVillagerId());
            if (!(entity instanceof VillagerEntity villager) || !villager.isAlive()) {
                cancelSession(player.getUuid());
                ModPackets.sendInterrogationEnd(player, "BELIEVED", 100, "", "system");
                continue;
            }

            villager.getLookControl().lookAt(player, 35.0f, 35.0f);
            session.decrementTick();

            if (villager.distanceTo(player) > ModConfig.get().escapeDistance) {
                toEscape.add(player.getUuid());
                continue;
            }

            if (session.getRemainingTicks() % 5 == 0) {
                String status = session.isEvaluating()
                        ? (ModConfig.get().isRussian() ? "Хозяин обдумывает ваши слова..." : "Thinking about your excuse...")
                        : (VoicechatBridge.isPlayerSpeaking(player.getUuid())
                        ? (ModConfig.get().isRussian() ? "🎙 Слушаю ваш голос..." : "🎙 Listening to your voice...")
                        : "");
                ModPackets.sendInterrogationUpdate(
                        player,
                        session.getRemainingTicks() / 20.0f,
                        status,
                        VoicechatBridge.isPlayerSpeaking(player.getUuid())
                );
            }

            if (session.getRemainingTicks() <= 0 && !session.isEvaluating()) {
                toTimeout.add(player.getUuid());
            }
        }

        for (UUID pid : toEscape) {
            finishFailure(server, pid, ModConfig.get().isRussian()
                    ? "Сбегаешь?! Значит точно грабитель! Голем, держи его!"
                    : "Running away?! Definitely a thief! Golem, stop them!");
        }
        for (UUID pid : toTimeout) {
            finishFailure(server, pid, ModConfig.get().isRussian()
                    ? "Время вышло! Молчание — знак вины! Голем, вышвырни его!"
                    : "Time's up! Silence means guilt! Golem, throw them out!");
        }
    }

    public static boolean isEvaluating(UUID playerId) {
        InterrogationSession session = ACTIVE_SESSIONS.get(playerId);
        return session != null && session.isEvaluating();
    }

    public static void submitExcuse(ServerPlayerEntity player, String rawText, ExcuseSource source) {
        InterrogationSession session = ACTIVE_SESSIONS.get(player.getUuid());
        if (session == null) {
            return;
        }
        ModConfig cfg = ModConfig.get();
        boolean ru = cfg.isRussian();
        if (session.isEvaluating()) {
            player.sendMessage(Text.literal(ru
                    ? "§e[Тайный Санта] Подождите, хозяин ещё обдумывает ваш ответ..."
                    : "§e[Santa Sneak] Hold on, the homeowner is still thinking..."), true);
            return;
        }
        String text = rawText == null ? "" : rawText.trim();
        if (text.length() > 300) {
            text = text.substring(0, 300);
        }
        if (text.isEmpty()) {
            return;
        }

        ServerWorld world = player.getServerWorld();
        Entity ent = world.getEntity(session.getVillagerId());
        if (!(ent instanceof VillagerEntity villager) || !villager.isAlive()) {
            cancelSession(player.getUuid());
            player.removeStatusEffect(StatusEffects.SLOWNESS);
            ModPackets.sendInterrogationEnd(player, "BELIEVED", 100, "", "system");
            return;
        }

        session.setEvaluating(true);

        // Echo player's excuse privately (so global chat stays clean in multiplayer!)
        String sourceTag = source == ExcuseSource.VOICE ? "🎙" : "💬";
        String youLabel = ru ? "[Вы]" : "[You]";
        player.sendMessage(Text.literal("§b" + sourceTag + " " + youLabel + ": §f" + text), false);
        ModPackets.sendInterrogationUpdate(player, session.getRemainingTicks() / 20.0f,
                ru ? "Хозяин оценивает ваше оправдание..." : "Evaluating your excuse...", false);

        Deque<String> history = EXCUSE_HISTORY.computeIfAbsent(player.getUuid(), k -> new ArrayDeque<>());
        List<String> prevList = new ArrayList<>(history);
        boolean openedChest = ShiftManager.getShift(player.getUuid())
                .map(s -> (world.getTime() - s.getLastChestOpenTick()) < 20 * 45)
                .orElse(false);

        InterrogationContext ctx = new InterrogationContext(
                player.getGameProfile().getName(),
                session.getResidentName(),
                session.getCurrentQuestion(),
                ModItems.countSantaArmorPieces(player),
                ModItems.isHoldingGift(player),
                ShiftManager.hasGiftDeliveredNear(player, villager.getBlockPos()),
                openedChest,
                prevList,
                session.isFollowUp(),
                ru,
                source
        );

        String submittedText = text;
        MinecraftServer server = player.getServer();
        UUID playerId = player.getUuid();
        ASYNC_POOL.submit(() -> {
            ExcuseResult result;
            try {
                result = EVALUATOR.evaluate(submittedText, ctx);
            } catch (Throwable t) {
                result = new LocalExcuseEvaluator().evaluate(submittedText, ctx);
            }
            ExcuseResult finalResult = result;
            if (server != null) {
                server.execute(() -> handleResult(server, playerId, submittedText, finalResult));
            } else {
                session.setEvaluating(false);
            }
        });
    }

    private static void handleResult(MinecraftServer server, UUID playerId, String submittedText, ExcuseResult result) {
        InterrogationSession session = ACTIVE_SESSIONS.get(playerId);
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
        if (session == null || player == null) {
            return;
        }
        session.setEvaluating(false);

        // Save to recent excuse history (max 3 entries for anti-repeat check)
        Deque<String> history = EXCUSE_HISTORY.computeIfAbsent(playerId, k -> new ArrayDeque<>());
        history.addLast(submittedText);
        while (history.size() > 3) {
            history.removeFirst();
        }

        ServerWorld world = player.getServerWorld();
        Entity entity = world.getEntity(session.getVillagerId());
        VillagerEntity villager = entity instanceof VillagerEntity v ? v : null;
        ModConfig cfg = ModConfig.get();
        boolean ru = cfg.isRussian();

        if (result.verdict() == ExcuseVerdict.BELIEVED) {
            ACTIVE_SESSIONS.remove(playerId);
            player.removeStatusEffect(StatusEffects.SLOWNESS);
            if (villager != null) {
                StealthManager.ignorePlayerTemporarily(playerId, villager.getUuid(), world.getTime() + 20 * 60);
            }
            ShiftManager.getShift(playerId).ifPresent(shift -> {
                shift.addScore(60);
                shift.incrementBelieved();
            });
            world.playSound(null, player.getBlockPos(), ModSounds.EXCUSE_BELIEVED, SoundCategory.PLAYERS, 1.0f, 1.05f);
            ModPackets.sendInterrogationEnd(player, "BELIEVED", result.score(), result.npcReply(), result.providerName());
            player.sendMessage(Text.literal("§a§l[" + session.getResidentName() + "] §f" + result.npcReply()
                    + " §7(+" + 60 + " / " + result.score() + "% [" + result.providerName() + "])"), false);
            return;
        }

        if (result.verdict() == ExcuseVerdict.SKEPTICAL && !session.isFollowUp()) {
            session.setFollowUp(true);
            session.setCurrentQuestion(result.npcReply());
            session.setRemainingTicks(cfg.followUpDurationSeconds * 20);
            world.playSound(null, player.getBlockPos(), ModSounds.EXCUSE_SKEPTICAL, SoundCategory.NEUTRAL, 1.0f, 1.0f);
            ModPackets.sendInterrogationStart(
                    player,
                    session.getResidentName(),
                    result.npcReply(),
                    cfg.followUpDurationSeconds,
                    true,
                    ModItems.countSantaArmorPieces(player),
                    ModItems.isHoldingGift(player),
                    villager != null && ShiftManager.hasGiftDeliveredNear(player, villager.getBlockPos()),
                    result.providerName(),
                    VoicechatBridge.buildVoiceHint(playerId, ru)
            );
            player.sendMessage(Text.literal("§e§l[" + session.getResidentName() + "] §f" + result.npcReply()
                    + " §7(" + result.score() + "% — " + (ru ? "уточните ответ!" : "clarify!") + ")"), false);
            return;
        }

        // REJECTED -> Iron Golem aggro + ejection!
        finishFailureWithReply(server, playerId, result);
    }

    private static void finishFailure(MinecraftServer server, UUID playerId, String reply) {
        finishFailureWithReply(server, playerId, new ExcuseResult(ExcuseVerdict.REJECTED, 0, reply, "system"));
    }

    private static void finishFailureWithReply(MinecraftServer server, UUID playerId, ExcuseResult result) {
        InterrogationSession session = ACTIVE_SESSIONS.remove(playerId);
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
        if (session == null || player == null) {
            return;
        }
        player.removeStatusEffect(StatusEffects.SLOWNESS);
        ModPackets.sendInterrogationEnd(player, "REJECTED", result.score(), result.npcReply(), result.providerName());
        player.sendMessage(Text.literal("§c§l[" + session.getResidentName() + "] §f" + result.npcReply()
                + " §7(" + result.score() + "% [" + result.providerName() + "])"), false);

        ServerWorld world = player.getServerWorld();
        Entity ent = world.getEntity(session.getVillagerId());
        if (ent instanceof VillagerEntity villager && villager.isAlive()) {
            PenaltyManager.applyGolemPenaltyAndEject(world, player, villager);
            StealthManager.ignorePlayerTemporarily(playerId, villager.getUuid(), world.getTime() + 20 * 12);
        }
    }

    public static void cancelSession(UUID playerId) {
        ACTIVE_SESSIONS.remove(playerId);
    }

    public static void clearHistory(UUID playerId) {
        EXCUSE_HISTORY.remove(playerId);
    }

    public static String getActiveEvaluatorLabel() {
        return EVALUATOR.activeProviderLabel();
    }

    public static void sendVoiceStatusUpdate(ServerPlayerEntity player, String statusLine, boolean speaking) {
        InterrogationSession session = ACTIVE_SESSIONS.get(player.getUuid());
        if (session != null) {
            ModPackets.sendInterrogationUpdate(player, session.getRemainingTicks() / 20.0f, statusLine, speaking);
        }
    }

    private InterrogationManager() {}
}

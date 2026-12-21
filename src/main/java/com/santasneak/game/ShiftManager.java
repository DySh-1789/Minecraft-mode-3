package com.santasneak.game;

import com.santasneak.config.ModConfig;
import com.santasneak.interrogation.InterrogationManager;
import com.santasneak.item.SantaSackItem;
import com.santasneak.registry.ModItems;
import com.santasneak.registry.ModSounds;
import com.santasneak.stealth.StealthManager;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ShiftManager {
    private static final Map<UUID, ShiftState> ACTIVE_SHIFTS = new ConcurrentHashMap<>();

    public static boolean hasActiveShift(ServerPlayerEntity player) {
        return ACTIVE_SHIFTS.containsKey(player.getUuid());
    }

    public static Optional<ShiftState> getShift(UUID playerId) {
        return Optional.ofNullable(ACTIVE_SHIFTS.get(playerId));
    }

    public static void startShift(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        ModConfig cfg = ModConfig.get();
        boolean ru = cfg.isRussian();

        List<HouseTarget> targets = HouseScanner.scanNearbyHouses(
                world, player.getBlockPos(), cfg.houseScanRadius, cfg.maxTargetsPerShift);

        if (targets.isEmpty()) {
            player.sendMessage(Text.literal(ru
                    ? "§c[Тайный Санта] §fПоблизости не найдено домов с ёлками или кроватями! Используйте §e/santa spawn_house§f или подойдите к деревне."
                    : "§c[Santa Sneak] §fNo festive houses or village beds found nearby! Run §e/santa spawn_house§f or head to a village."), false);
            return;
        }

        if (cfg.forceNightOnShiftStart && world.isDay()
                && (player.getServer() == null || player.getServer().getCurrentPlayerCount() <= 1)) {
            world.setTimeOfDay(15000L);
        }

        ShiftState state = new ShiftState(player.getUuid(), targets, world.getTime());
        ACTIVE_SHIFTS.put(player.getUuid(), state);
        StealthManager.clearPlayer(player.getUuid());
        equipSantaStarterKit(player, Math.max(targets.size() + 4, SantaSackItem.DEFAULT_GIFTS));

        world.playSound(null, player.getBlockPos(), ModSounds.SLEIGH_BELL, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.sendMessage(Text.literal(ru
                ? "§6§l[Тайный Санта] §eСмена началась! §fДоставьте подарки в §a" + targets.size() + "§f домов. Старайтесь не шуметь!"
                : "§6§l[Santa Sneak] §eShift started! §fDeliver gifts to §a" + targets.size() + "§f houses. Stay quiet!"), false);
        sendStatusToChat(player);
    }

    public static void endShift(ServerPlayerEntity player, boolean completedAll) {
        ShiftState state = ACTIVE_SHIFTS.remove(player.getUuid());
        InterrogationManager.cancelSession(player.getUuid());
        StealthManager.clearPlayer(player.getUuid());
        NoiseManager.clear(player.getUuid());

        if (state == null) {
            return;
        }
        boolean ru = ModConfig.get().isRussian();
        String rank = state.computeRank();
        if (completedAll) {
            player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.EXCUSE_BELIEVED, SoundCategory.PLAYERS, 1.0f, 1.1f);
        }
        player.sendMessage(Text.literal(ru
                ? "§6§l[Итоги смены] §fПодарки: §a" + state.getDeliveredCount() + "/" + state.getTotalTargets()
                + " §7| §fПойманы: §e" + state.getTimesCaught()
                + " §7| §fПоверили: §a" + state.getExcusesBelieved()
                + " §7| §fПровалов: §c" + state.getExcusesRejected()
                + " §7| §fОчки: §b" + state.getScore()
                + " §7| §fРанг: §6§l" + rank
                : "§6§l[Shift Summary] §fGifts: §a" + state.getDeliveredCount() + "/" + state.getTotalTargets()
                + " §7| §fCaught: §e" + state.getTimesCaught()
                + " §7| §fBelieved: §a" + state.getExcusesBelieved()
                + " §7| §fRejected: §c" + state.getExcusesRejected()
                + " §7| §fScore: §b" + state.getScore()
                + " §7| §fRank: §6§l" + rank), false);
    }

    public static void onGiftPlaced(ServerWorld world, ServerPlayerEntity player, BlockPos giftPos) {
        ShiftState state = ACTIVE_SHIFTS.get(player.getUuid());
        boolean ru = ModConfig.get().isRussian();
        if (state == null) {
            return;
        }
        for (HouseTarget target : state.getTargets()) {
            if (!target.isDelivered() && target.getTreePos().isWithinDistance(giftPos, 4.5)) {
                target.setDelivered(true);
                state.addScore(150);
                world.playSound(null, giftPos, ModSounds.GIFT_PLACED, SoundCategory.PLAYERS, 1.0f, 1.15f);
                player.sendMessage(Text.literal(ru
                        ? "§a[Тайный Санта] 🎁 Подарок доставлен! §f(" + state.getDeliveredCount() + "/" + state.getTotalTargets() + ") §e+150 очков"
                        : "§a[Santa Sneak] 🎁 Gift delivered! §f(" + state.getDeliveredCount() + "/" + state.getTotalTargets() + ") §e+150 pts"), false);
                if (state.allDelivered()) {
                    endShift(player, true);
                }
                return;
            }
        }
    }

    public static boolean hasGiftDeliveredNear(ServerPlayerEntity player, BlockPos pos) {
        ShiftState state = ACTIVE_SHIFTS.get(player.getUuid());
        if (state == null) return false;
        for (HouseTarget target : state.getTargets()) {
            if (target.isDelivered() && target.getTreePos().isWithinDistance(pos, 14.0)) {
                return true;
            }
        }
        return false;
    }

    public static void sendStatusToChat(ServerPlayerEntity player) {
        boolean ru = ModConfig.get().isRussian();
        ShiftState state = ACTIVE_SHIFTS.get(player.getUuid());
        if (state == null) {
            player.sendMessage(Text.literal(ru
                    ? "§e[Тайный Санта] §fНет активной смены. Нажмите §6Shift+ПКМ колокольчиком§f или введите §e/santa start§f."
                    : "§e[Santa Sneak] §fNo active shift. §6Shift+Right-click the Bell§f or run §e/santa start§f."), false);
            return;
        }
        player.sendMessage(Text.literal(ru
                ? "§6=== Список доставок (" + state.getDeliveredCount() + "/" + state.getTotalTargets() + ") | Очки: " + state.getScore() + " ==="
                : "§6=== Delivery List (" + state.getDeliveredCount() + "/" + state.getTotalTargets() + ") | Score: " + state.getScore() + " ==="), false);
        int idx = 1;
        String unit = ru ? "м" : "m";
        for (HouseTarget target : state.getTargets()) {
            BlockPos p = target.getTreePos();
            int dist = (int) Math.sqrt(player.getBlockPos().getSquaredDistance(p));
            String badge = target.isDelivered()
                    ? (ru ? "§a✔ Доставлено" : "§a✔ Delivered")
                    : (target.isAlerted() ? (ru ? "§c⚠ Тревога" : "§c⚠ Alerted") : (ru ? "§e⏳ Ожидает" : "§e⏳ Pending"));
            player.sendMessage(Text.literal("§7#" + idx++ + " §f[" + p.getX() + ", " + p.getY() + ", " + p.getZ() + "] §7(" + dist + unit + ") " + badge), false);
        }
    }

    public static void equipSantaStarterKit(ServerPlayerEntity player, int giftsCount) {
        if (player.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) {
            player.equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.SANTA_HAT));
        }
        if (player.getEquippedStack(EquipmentSlot.CHEST).isEmpty()) {
            player.equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.SANTA_COAT));
        }
        if (player.getEquippedStack(EquipmentSlot.LEGS).isEmpty()) {
            player.equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.SANTA_PANTS));
        }
        if (player.getEquippedStack(EquipmentSlot.FEET).isEmpty()) {
            player.equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.SANTA_BOOTS));
        }

        boolean hasSack = false;
        boolean hasList = false;
        boolean hasBell = false;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (st.isOf(ModItems.SANTA_SACK)) {
                SantaSackItem.setGifts(st, Math.max(SantaSackItem.getGifts(st), giftsCount));
                hasSack = true;
            }
            if (st.isOf(ModItems.DELIVERY_LIST)) hasList = true;
            if (st.isOf(ModItems.SANTA_BELL)) hasBell = true;
        }
        if (!hasSack) {
            ItemStack sack = new ItemStack(ModItems.SANTA_SACK);
            SantaSackItem.setGifts(sack, giftsCount);
            giveOrDrop(player, sack);
        }
        if (!hasList) {
            giveOrDrop(player, new ItemStack(ModItems.DELIVERY_LIST));
        }
        if (!hasBell) {
            giveOrDrop(player, new ItemStack(ModItems.SANTA_BELL));
        }
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    public static void onPlayerDisconnect(UUID playerId) {
        ACTIVE_SHIFTS.remove(playerId);
        InterrogationManager.cancelSession(playerId);
        InterrogationManager.clearHistory(playerId);
        StealthManager.clearPlayer(playerId);
        NoiseManager.clear(playerId);
    }

    private ShiftManager() {}
}

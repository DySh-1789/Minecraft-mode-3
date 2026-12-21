package com.santasneak.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.santasneak.compat.voicechat.VoicechatBridge;
import com.santasneak.config.ModConfig;
import com.santasneak.game.ShiftManager;
import com.santasneak.interrogation.InterrogationManager;
import com.santasneak.worldgen.FestiveHouseBuilder;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class SantaCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("santa")
                .then(CommandManager.literal("start")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            ShiftManager.startShift(player);
                            return 1;
                        }))
                .then(CommandManager.literal("stop")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            ShiftManager.endShift(player, false);
                            return 1;
                        }))
                .then(CommandManager.literal("status")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            ShiftManager.sendStatusToChat(player);
                            boolean ru = ModConfig.get().isRussian();
                            player.sendMessage(Text.literal((ru ? "§7Оценка оправданий: §b" : "§7Evaluator: §b")
                                    + InterrogationManager.getActiveEvaluatorLabel()
                                    + (ru ? " §7| Simple Voice Chat: " : " §7| Simple Voice Chat: ")
                                    + (VoicechatBridge.isPluginLoaded() ? "§aON" : "§eOFF")), false);
                            return 1;
                        }))
                .then(CommandManager.literal("kit")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            ShiftManager.equipSantaStarterKit(player, 12);
                            player.sendMessage(Text.literal(ModConfig.get().isRussian()
                                    ? "§a[Тайный Санта] §fВыдан костюм Санты, мешок с подарками, список и колокольчик!"
                                    : "§a[Santa Sneak] §fSanta suit, gift sack, delivery list, and sleigh bell granted!"), false);
                            return 1;
                        }))
                .then(CommandManager.literal("spawn_house")
                        .requires(src -> src.hasPermissionLevel(2))
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            ServerWorld world = player.getServerWorld();
                            BlockPos origin = FestiveHouseBuilder.buildForCommand(world, player.getBlockPos(), player.getHorizontalFacing());
                            player.sendMessage(Text.literal(ModConfig.get().isRussian()
                                    ? "§a[Тайный Санта] §fПостроен новогодний дом с дымоходом и ёлкой на [" + origin.getX() + ", " + origin.getY() + ", " + origin.getZ() + "]!"
                                    : "§a[Santa Sneak] §fBuilt a festive house with chimney & tree at [" + origin.getX() + ", " + origin.getY() + ", " + origin.getZ() + "]!"), false);
                            return 1;
                        }))
                .then(CommandManager.literal("ai")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.argument("mode", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    builder.suggest("local");
                                    builder.suggest("gemini");
                                    builder.suggest("grok");
                                    builder.suggest("auto");
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    String raw = StringArgumentType.getString(ctx, "mode").toUpperCase(Locale.ROOT);
                                    ModConfig cfg = ModConfig.get();
                                    try {
                                        cfg.excuseMode = ModConfig.ExcuseProviderMode.valueOf(raw);
                                        ModConfig.save();
                                        ctx.getSource().sendFeedback(() -> Text.literal("§a[Santa Sneak] Excuse mode set to §e" + cfg.excuseMode
                                                + " §7(active: " + InterrogationManager.getActiveEvaluatorLabel() + ")"), true);
                                        return 1;
                                    } catch (IllegalArgumentException e) {
                                        ctx.getSource().sendError(Text.literal("Invalid mode. Use: local, gemini, grok, auto"));
                                        return 0;
                                    }
                                })))
                .then(CommandManager.literal("reload")
                        .requires(src -> src.hasPermissionLevel(2))
                        .executes(ctx -> {
                            ModConfig.load();
                            ctx.getSource().sendFeedback(() -> Text.literal("§a[Santa Sneak] Config reloaded. Active evaluator: §b"
                                    + InterrogationManager.getActiveEvaluatorLabel()), true);
                            return 1;
                        }))
                .then(CommandManager.literal("config")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            com.santasneak.network.ModPackets.sendOpenConfig(player);
                            return 1;
                        }))
                .then(CommandManager.literal("debug_catch")
                        .requires(src -> src.hasPermissionLevel(2))
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            ServerWorld world = player.getServerWorld();
                            List<VillagerEntity> list = world.getEntitiesByClass(
                                    VillagerEntity.class, new Box(player.getBlockPos()).expand(24.0), VillagerEntity::isAlive);
                            VillagerEntity nearest = list.stream()
                                    .min(Comparator.comparingDouble(v -> v.squaredDistanceTo(player)))
                                    .orElse(null);
                            if (nearest == null) {
                                ctx.getSource().sendError(Text.literal("No villager within 24 blocks. Run /santa spawn_house first!"));
                                return 0;
                            }
                            InterrogationManager.startInterrogation(world, player, nearest);
                            return 1;
                        }))
        );
    }

    private SantaCommand() {}
}

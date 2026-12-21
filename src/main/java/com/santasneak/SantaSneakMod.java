package com.santasneak;

import com.santasneak.command.SantaCommand;
import com.santasneak.config.ModConfig;
import com.santasneak.game.NoiseManager;
import com.santasneak.game.ShiftManager;
import com.santasneak.interrogation.ExcuseSource;
import com.santasneak.interrogation.InterrogationManager;
import com.santasneak.network.ModPackets;
import com.santasneak.registry.ModBlocks;
import com.santasneak.registry.ModItemGroups;
import com.santasneak.registry.ModItems;
import com.santasneak.registry.ModSounds;
import com.santasneak.stealth.StealthManager;
import com.santasneak.worldgen.ModWorldgen;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SantaSneakMod implements ModInitializer {
    public static final String MOD_ID = "santasneak";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModConfig.load();
        ModSounds.init();
        ModBlocks.init();
        ModItems.init();
        ModItemGroups.init();
        ModWorldgen.init();
        ModPackets.registerServerReceivers();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                SantaCommand.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            StealthManager.tick(server);
            InterrogationManager.tick(server);
        });

        // Multiplayer-safe chat interception: ONLY intercepts messages from a player currently being interrogated!
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (sender != null && InterrogationManager.isInInterrogation(sender.getUuid())) {
                String content = message.getContent().getString();
                if (content != null && !content.isBlank()) {
                    InterrogationManager.submitExcuse(sender, content, ExcuseSource.CHAT);
                }
                return !ModConfig.get().interceptChatOnlyForCaughtPlayer;
            }
            return true;
        });

        // Track looting chests inside houses for interrogation honesty check + creaky chest noise
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (hand == net.minecraft.util.Hand.MAIN_HAND
                    && !player.shouldCancelInteraction()
                    && !world.isClient
                    && world instanceof ServerWorld serverWorld
                    && player instanceof ServerPlayerEntity serverPlayer) {
                var state = world.getBlockState(hitResult.getBlockPos());
                if (state.isOf(Blocks.CHEST) || state.isOf(Blocks.TRAPPED_CHEST) || state.isOf(Blocks.BARREL)) {
                    ShiftManager.getShift(serverPlayer.getUuid()).ifPresent(shift -> {
                        shift.markChestOpened(world.getTime());
                        NoiseManager.emitNoise(serverWorld, serverPlayer, Vec3d.ofCenter(hitResult.getBlockPos()), 10.0, 0.28f, "chest");
                    });
                }
            }
            return ActionResult.PASS;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                ShiftManager.onPlayerDisconnect(handler.getPlayer().getUuid()));

        LOGGER.info("Santa Sneak (Тайный Санта) initialized! Excuse mode: {}", ModConfig.get().excuseMode);
    }
}

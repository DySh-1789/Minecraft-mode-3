package com.santasneak.client;

import com.santasneak.client.hud.InterrogationHudOverlay;
import com.santasneak.client.hud.StealthHudOverlay;
import com.santasneak.config.ModConfig;
import com.santasneak.network.ModPackets;
import com.santasneak.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.particle.ParticleTypes;

public class SantaSneakClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CHRISTMAS_TREE, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CHIMNEY, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.MILK_AND_COOKIES, RenderLayer.getCutout());

        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            StealthHudOverlay.render(drawContext, tickDelta);
            InterrogationHudOverlay.render(drawContext, tickDelta);
        });

        ClientPlayNetworking.registerGlobalReceiver(ModPackets.STEALTH_HUD_S2C, (client, handler, buf, sender) -> {
            boolean active = buf.readBoolean();
            float suspicion = buf.readFloat();
            float noise = buf.readFloat();
            int delivered = buf.readInt();
            int total = buf.readInt();
            int score = buf.readInt();
            boolean caught = buf.readBoolean();
            boolean voiceConn = buf.readBoolean();
            client.execute(() -> {
                ClientHudState.shiftActive = active;
                ClientHudState.suspicion = suspicion;
                ClientHudState.noiseLevel = noise;
                ClientHudState.giftsDelivered = delivered;
                ClientHudState.giftsTotal = total;
                ClientHudState.score = score;
                ClientHudState.caught = caught;
                ClientHudState.voiceConnected = voiceConn;
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ModPackets.INTERROGATION_START_S2C, (client, handler, buf, sender) -> {
            String resident = buf.readString(80);
            String question = buf.readString(300);
            int duration = buf.readInt();
            boolean followUp = buf.readBoolean();
            int santaPieces = buf.readInt();
            boolean holdingGift = buf.readBoolean();
            boolean giftPlaced = buf.readBoolean();
            String provider = buf.readString(48);
            String voiceHint = buf.readString(120);
            client.execute(() -> {
                ClientHudState.interrogationOpen = true;
                ClientHudState.residentName = resident;
                ClientHudState.question = question;
                ClientHudState.maxDurationSeconds = Math.max(1, duration);
                ClientHudState.remainingSeconds = duration;
                ClientHudState.followUp = followUp;
                ClientHudState.santaPieces = santaPieces;
                ClientHudState.holdingGift = holdingGift;
                ClientHudState.giftPlaced = giftPlaced;
                ClientHudState.providerLabel = provider;
                ClientHudState.voiceHint = voiceHint;
                ClientHudState.statusLine = "";
                ClientHudState.speaking = false;
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ModPackets.INTERROGATION_UPDATE_S2C, (client, handler, buf, sender) -> {
            float rem = buf.readFloat();
            String status = buf.readString(260);
            boolean speaking = buf.readBoolean();
            client.execute(() -> {
                ClientHudState.remainingSeconds = rem;
                ClientHudState.statusLine = status;
                ClientHudState.speaking = speaking;
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ModPackets.INTERROGATION_END_S2C, (client, handler, buf, sender) -> {
            String verdict = buf.readString(24);
            int score = buf.readInt();
            String reply = buf.readString(300);
            buf.readString(32);
            client.execute(() -> {
                ClientHudState.interrogationOpen = false;
                ClientHudState.speaking = false;
                ClientHudState.statusLine = "";
                if (!reply.isEmpty()) {
                    ClientHudState.showResultBanner(verdict, score, reply);
                }
            });
        });

        // Subtle client-side snowfall during active Santa shifts
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!ClientHudState.shiftActive || !ModConfig.get().showSnowParticles) {
                return;
            }
            if (client.world == null || client.player == null || client.isPaused()) {
                return;
            }
            var rand = client.world.random;
            for (int i = 0; i < 4; i++) {
                double px = client.player.getX() + (rand.nextDouble() - 0.5) * 18.0;
                double py = client.player.getY() + 3.0 + rand.nextDouble() * 6.0;
                double pz = client.player.getZ() + (rand.nextDouble() - 0.5) * 18.0;
                client.world.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz,
                        (rand.nextDouble() - 0.5) * 0.02, -0.05, (rand.nextDouble() - 0.5) * 0.02);
            }
        });

        // Reset stale HUD/interrogation overlay when leaving a world or switching servers
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> client.execute(ClientHudState::resetAll));
    }
}

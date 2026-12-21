package com.santasneak.client;

import com.santasneak.client.gui.ApiConfigScreen;
import com.santasneak.client.hud.InterrogationHudOverlay;
import com.santasneak.client.hud.StealthHudOverlay;
import com.santasneak.config.ModConfig;
import com.santasneak.network.ModPackets;
import com.santasneak.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class SantaSneakClient implements ClientModInitializer {
    private static boolean startupPopupShown = false;
    private static KeyBinding openConfigKey;

    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CHRISTMAS_TREE, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CHIMNEY, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.MILK_AND_COOKIES, RenderLayer.getCutout());

        openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.santasneak.open_config",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_O,
                "category.santasneak.main"
        ));

        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            StealthHudOverlay.render(drawContext, tickDelta);
            InterrogationHudOverlay.render(drawContext, tickDelta);
        });

        // Add "Santa API" button on TitleScreen and open ApiConfigScreen automatically on first launch
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(
                        ButtonWidget.builder(Text.literal("🎄 Santa API"),
                                        btn -> client.setScreen(new ApiConfigScreen(screen, false)))
                                .dimensions(8, 8, 82, 20)
                                .build()
                );

                if (!startupPopupShown && ModConfig.get().showApiSetupOnLaunch) {
                    startupPopupShown = true;
                    client.execute(() -> client.setScreen(new ApiConfigScreen(screen, true)));
                }
            }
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

        ClientPlayNetworking.registerGlobalReceiver(ModPackets.OPEN_CONFIG_S2C, (client, handler, buf, sender) ->
                client.execute(() -> client.setScreen(new ApiConfigScreen(client.currentScreen, false))));

        // Keybind + subtle client-side snowfall during active Santa shifts
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openConfigKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ApiConfigScreen(null, false));
                }
            }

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

        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> client.execute(ClientHudState::resetAll));
    }
}

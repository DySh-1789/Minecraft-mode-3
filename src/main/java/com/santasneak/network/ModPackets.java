package com.santasneak.network;

import com.santasneak.SantaSneakMod;
import com.santasneak.interrogation.ExcuseSource;
import com.santasneak.interrogation.InterrogationManager;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class ModPackets {
    public static final Identifier STEALTH_HUD_S2C = new Identifier(SantaSneakMod.MOD_ID, "stealth_hud");
    public static final Identifier INTERROGATION_START_S2C = new Identifier(SantaSneakMod.MOD_ID, "interrogation_start");
    public static final Identifier INTERROGATION_UPDATE_S2C = new Identifier(SantaSneakMod.MOD_ID, "interrogation_update");
    public static final Identifier INTERROGATION_END_S2C = new Identifier(SantaSneakMod.MOD_ID, "interrogation_end");
    public static final Identifier OPEN_CONFIG_S2C = new Identifier(SantaSneakMod.MOD_ID, "open_config");

    public static final Identifier SUBMIT_EXCUSE_C2S = new Identifier(SantaSneakMod.MOD_ID, "submit_excuse");

    public static void sendOpenConfig(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, OPEN_CONFIG_S2C, PacketByteBufs.empty());
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(SUBMIT_EXCUSE_C2S, (server, player, handler, buf, responseSender) -> {
            String text = buf.readString(320);
            if (buf.readableBytes() > 0) {
                buf.readString(32); // consume legacy source field without trusting client-spoofed VOICE
            }
            server.execute(() -> InterrogationManager.submitExcuse(player, text, ExcuseSource.CHAT));
        });
    }

    public static void sendStealthHud(ServerPlayerEntity player, boolean shiftActive, float suspicion, float noiseLevel,
                                      int delivered, int total, int score, boolean caught, boolean voiceConnected) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(shiftActive);
        buf.writeFloat(suspicion);
        buf.writeFloat(noiseLevel);
        buf.writeInt(delivered);
        buf.writeInt(total);
        buf.writeInt(score);
        buf.writeBoolean(caught);
        buf.writeBoolean(voiceConnected);
        ServerPlayNetworking.send(player, STEALTH_HUD_S2C, buf);
    }

    public static void sendInterrogationStart(ServerPlayerEntity player, String residentName, String question,
                                              int durationSeconds, boolean isFollowUp, int santaPieces,
                                              boolean holdingGift, boolean giftPlaced, String providerLabel,
                                              String voiceHint) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(residentName, 80);
        buf.writeString(question, 300);
        buf.writeInt(durationSeconds);
        buf.writeBoolean(isFollowUp);
        buf.writeInt(santaPieces);
        buf.writeBoolean(holdingGift);
        buf.writeBoolean(giftPlaced);
        buf.writeString(providerLabel, 48);
        buf.writeString(voiceHint, 120);
        ServerPlayNetworking.send(player, INTERROGATION_START_S2C, buf);
    }

    public static void sendInterrogationUpdate(ServerPlayerEntity player, float remainingSeconds,
                                               String statusLine, boolean speaking) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeFloat(remainingSeconds);
        buf.writeString(statusLine, 260);
        buf.writeBoolean(speaking);
        ServerPlayNetworking.send(player, INTERROGATION_UPDATE_S2C, buf);
    }

    public static void sendInterrogationEnd(ServerPlayerEntity player, String verdict, int score,
                                            String npcReply, String provider) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(verdict, 24);
        buf.writeInt(score);
        buf.writeString(npcReply, 300);
        buf.writeString(provider, 32);
        ServerPlayNetworking.send(player, INTERROGATION_END_S2C, buf);
    }

    private ModPackets() {}
}

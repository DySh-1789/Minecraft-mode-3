package com.santasneak.compat.voicechat;

import com.santasneak.SantaSneakMod;
import com.santasneak.config.ModConfig;
import com.santasneak.interrogation.ExcuseSource;
import com.santasneak.interrogation.InterrogationManager;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerConnectedEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Optional Simple Voice Chat integration entrypoint.
 * Captures Opus voice frames when a player is caught in an interrogation,
 * decodes them to 16kHz WAV with silence detection, transcribes via VoiceSttService
 * (Gemini multimodal audio or Whisper API), and submits the spoken excuse automatically!
 */
public class SantaVoicechatPlugin implements VoicechatPlugin {
    private static final class VoiceBuffer {
        final List<short[]> chunks = new ArrayList<>();
        int totalSamples = 0;
        long lastVoiceMs = 0L;
        long startedMs = 0L;
        ServerPlayerEntity lastPlayer;

        synchronized void append(short[] pcm16k, ServerPlayerEntity player, long now) {
            if (chunks.isEmpty()) {
                startedMs = now;
            }
            chunks.add(pcm16k);
            totalSamples += pcm16k.length;
            lastVoiceMs = now;
            lastPlayer = player;
        }

        synchronized short[] drain() {
            short[] out = new short[totalSamples];
            int offset = 0;
            for (short[] c : chunks) {
                System.arraycopy(c, 0, out, offset, c.length);
                offset += c.length;
            }
            chunks.clear();
            totalSamples = 0;
            return out;
        }
    }

    private final Map<UUID, OpusDecoder> decoders = new ConcurrentHashMap<>();
    private final Map<UUID, VoiceBuffer> buffers = new ConcurrentHashMap<>();
    private volatile VoicechatServerApi serverApi;

    private final ExecutorService sttExecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "santasneak-voice-stt");
        t.setDaemon(true);
        return t;
    });
    private final ScheduledExecutorService flusher = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "santasneak-voice-flush");
        t.setDaemon(true);
        return t;
    });

    @Override
    public String getPluginId() {
        return SantaSneakMod.MOD_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
        VoicechatBridge.markPluginLoaded();
        SantaSneakMod.LOGGER.info("Simple Voice Chat plugin initialized for Santa Sneak!");
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, this::onServerStarted);
        registration.registerEvent(PlayerConnectedEvent.class, this::onPlayerConnected);
        registration.registerEvent(PlayerDisconnectedEvent.class, this::onPlayerDisconnected);
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
    }

    private void onServerStarted(VoicechatServerStartedEvent event) {
        this.serverApi = event.getVoicechat();
        flusher.scheduleAtFixedRate(this::flushReadyBuffers, 200, 200, TimeUnit.MILLISECONDS);
    }

    private void onPlayerConnected(PlayerConnectedEvent event) {
        VoicechatConnection conn = event.getConnection();
        if (conn != null && conn.getPlayer() != null) {
            VoicechatBridge.setPlayerConnected(conn.getPlayer().getUuid(), true);
        }
    }

    private void onPlayerDisconnected(PlayerDisconnectedEvent event) {
        UUID uuid = event.getPlayerUuid();
        VoicechatBridge.setPlayerConnected(uuid, false);
        buffers.remove(uuid);
        OpusDecoder dec = decoders.remove(uuid);
        if (dec != null) {
            dec.close();
        }
    }

    private void onMicrophonePacket(MicrophonePacketEvent event) {
        VoicechatConnection sender = event.getSenderConnection();
        if (sender == null || sender.getPlayer() == null || serverApi == null) {
            return;
        }
        UUID uuid = sender.getPlayer().getUuid();
        VoicechatBridge.setPlayerConnected(uuid, true);

        if (!InterrogationManager.isInInterrogation(uuid)) {
            buffers.remove(uuid);
            return;
        }
        if (!VoicechatBridge.isSttConfigured()) {
            return;
        }

        Object rawPlayer = sender.getPlayer().getPlayer();
        if (!(rawPlayer instanceof ServerPlayerEntity player)) {
            return;
        }

        byte[] opusData = event.getPacket().getOpusEncodedData();
        if (opusData == null || opusData.length == 0) {
            return;
        }

        OpusDecoder decoder = decoders.computeIfAbsent(uuid, k -> serverApi.createDecoder());
        short[] pcm48k = decoder.decode(opusData);
        if (pcm48k == null || pcm48k.length == 0) {
            return;
        }

        short[] pcm16k = AudioWavEncoder.downsample48kTo16k(pcm48k);
        double rms = AudioWavEncoder.computeRms(pcm16k);
        long now = System.currentTimeMillis();

        if (rms >= ModConfig.get().voiceMinRms) {
            VoicechatBridge.markSpeaking(uuid, 650);
            VoiceBuffer buf = buffers.computeIfAbsent(uuid, k -> new VoiceBuffer());
            buf.append(pcm16k, player, now);
        }
    }

    private void flushReadyBuffers() {
        long now = System.currentTimeMillis();
        ModConfig cfg = ModConfig.get();
        int silenceMs = cfg.voiceSilenceMs;
        int maxMs = cfg.voiceMaxSeconds * 1000;

        for (Map.Entry<UUID, VoiceBuffer> entry : buffers.entrySet()) {
            UUID uuid = entry.getKey();
            VoiceBuffer buf = entry.getValue();
            if (buf.totalSamples == 0) {
                continue;
            }
            if (!InterrogationManager.isInInterrogation(uuid)) {
                buffers.remove(uuid);
                continue;
            }
            boolean silenceElapsed = (now - buf.lastVoiceMs) >= silenceMs;
            boolean maxReached = (now - buf.startedMs) >= maxMs;
            if (!silenceElapsed && !maxReached) {
                continue;
            }

            short[] pcm16k = buf.drain();
            ServerPlayerEntity player = buf.lastPlayer;
            buffers.remove(uuid);
            if (player == null || pcm16k.length < AudioWavEncoder.TARGET_SAMPLE_RATE / 3) {
                continue;
            }

            sttExecutor.submit(() -> {
                try {
                    MinecraftServer server = player.getServer();
                    if (server != null) {
                        server.execute(() -> InterrogationManager.sendVoiceStatusUpdate(
                                player,
                                cfg.isRussian() ? "Распознаю вашу речь..." : "Transcribing your voice...",
                                false
                        ));
                    }
                    byte[] wav = AudioWavEncoder.encodePcmToWav(pcm16k);
                    Optional<String> transcript = VoiceSttService.transcribe(wav);
                    if (transcript.isPresent() && server != null) {
                        String spoken = transcript.get();
                        server.execute(() -> InterrogationManager.submitExcuse(player, spoken, ExcuseSource.VOICE));
                    } else if (server != null) {
                        server.execute(() -> InterrogationManager.sendVoiceStatusUpdate(
                                player,
                                cfg.isRussian() ? "Не расслышал — повторите или напишите в чат" : "Didn't catch that — repeat or use chat",
                                false
                        ));
                    }
                } catch (Exception e) {
                    SantaSneakMod.LOGGER.warn("Failed processing voice excuse for {}: {}", uuid, e.getMessage());
                }
            });
        }
    }
}

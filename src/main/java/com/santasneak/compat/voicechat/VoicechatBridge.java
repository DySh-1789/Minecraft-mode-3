package com.santasneak.compat.voicechat;

import com.santasneak.config.ModConfig;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dependency-free bridge queried by common mod code so the mod runs cleanly
 * even when Simple Voice Chat is NOT installed.
 */
public final class VoicechatBridge {
    private static volatile boolean pluginLoaded = false;
    private static final Set<UUID> CONNECTED_PLAYERS = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> SPEAKING_UNTIL_MS = new ConcurrentHashMap<>();

    public static void markPluginLoaded() {
        pluginLoaded = true;
    }

    public static boolean isPluginLoaded() {
        return pluginLoaded;
    }

    public static void setPlayerConnected(UUID playerId, boolean connected) {
        if (connected) {
            CONNECTED_PLAYERS.add(playerId);
        } else {
            CONNECTED_PLAYERS.remove(playerId);
            SPEAKING_UNTIL_MS.remove(playerId);
        }
    }

    public static boolean isPlayerConnected(UUID playerId) {
        return pluginLoaded && CONNECTED_PLAYERS.contains(playerId);
    }

    public static void markSpeaking(UUID playerId, long durationMs) {
        SPEAKING_UNTIL_MS.put(playerId, System.currentTimeMillis() + durationMs);
    }

    public static boolean isPlayerSpeaking(UUID playerId) {
        Long until = SPEAKING_UNTIL_MS.get(playerId);
        return until != null && until > System.currentTimeMillis();
    }

    public static boolean isSttConfigured() {
        ModConfig cfg = ModConfig.get();
        return switch (cfg.voiceSttMode) {
            case DISABLED -> false;
            case GEMINI -> !cfg.resolveGeminiApiKey().isBlank();
            case WHISPER_API -> !cfg.resolveWhisperApiKey().isBlank();
            case AUTO -> !cfg.resolveGeminiApiKey().isBlank() || !cfg.resolveWhisperApiKey().isBlank();
        };
    }

    public static String buildVoiceHint(UUID playerId, boolean ru) {
        if (!pluginLoaded) {
            return ru ? "Чат (установите Simple Voice Chat для голоса)" : "Chat (install Simple Voice Chat for voice)";
        }
        if (!CONNECTED_PLAYERS.contains(playerId)) {
            return ru ? "Чат (подключите микрофон в Simple Voice Chat)" : "Chat (connect mic in Simple Voice Chat)";
        }
        if (!isSttConfigured()) {
            return ru ? "Чат (добавьте GEMINI_API_KEY/WHISPER ключ для STT)" : "Chat (add GEMINI_API_KEY/WHISPER key for STT)";
        }
        return ru ? "Говорите в Simple Voice Chat или пишите в чат!" : "Speak in Simple Voice Chat or type in chat!";
    }

    private VoicechatBridge() {}
}

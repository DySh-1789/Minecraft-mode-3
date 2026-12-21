package com.santasneak.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.santasneak.SantaSneakMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "santasneak.json";

    public enum ExcuseProviderMode {
        LOCAL,
        GEMINI,
        GROK,
        AUTO
    }

    public enum VoiceSttMode {
        AUTO,
        GEMINI,
        WHISPER_API,
        DISABLED
    }

    // Excuse evaluation settings
    public ExcuseProviderMode excuseMode = ExcuseProviderMode.AUTO;
    public String geminiApiKey = "";
    public String geminiModel = "gemini-2.5-flash";
    public String geminiEndpoint = "https://generativelanguage.googleapis.com/v1beta/models";

    public String grokApiKey = "";
    public String grokModel = "grok-3-mini";
    public String grokEndpoint = "https://api.x.ai/v1/chat/completions";

    public int llmTimeoutMs = 4500;

    // Simple Voice Chat STT settings
    public VoiceSttMode voiceSttMode = VoiceSttMode.AUTO;
    public String whisperEndpoint = "https://api.openai.com/v1/audio/transcriptions";
    public String whisperApiKey = "";
    public String whisperModel = "whisper-1";
    public int voiceSilenceMs = 950;
    public int voiceMaxSeconds = 8;
    public int voiceMinRms = 450;

    // Gameplay settings
    public String language = "ru";
    public int interrogationDurationSeconds = 20;
    public int followUpDurationSeconds = 12;
    public double detectionRadius = 14.0;
    public int houseScanRadius = 96;
    public int maxTargetsPerShift = 5;
    public boolean forceNightOnShiftStart = true;
    public boolean summonGolemIfMissing = true;
    public double golemSearchRadius = 48.0;
    public double escapeDistance = 9.0;
    public double ejectPushStrength = 1.15;
    public boolean showSnowParticles = true;
    public boolean interceptChatOnlyForCaughtPlayer = true;
    public boolean showApiSetupOnLaunch = true;

    private static ModConfig instance = new ModConfig();

    public static ModConfig get() {
        return instance;
    }

    public static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static void load() {
        Path path = getConfigPath();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    instance = loaded;
                }
            } catch (Exception e) {
                SantaSneakMod.LOGGER.warn("Failed to read {}, using defaults: {}", path, e.getMessage());
                instance = new ModConfig();
            }
        } else {
            instance = new ModConfig();
            save();
        }
    }

    public static void save() {
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            SantaSneakMod.LOGGER.warn("Failed to save {}: {}", path, e.getMessage());
        }
    }

    public void sanitize() {
        if (excuseMode == null) excuseMode = ExcuseProviderMode.AUTO;
        if (voiceSttMode == null) voiceSttMode = VoiceSttMode.AUTO;
        if (language == null || language.isBlank()) language = "ru";
        if (geminiModel == null || geminiModel.isBlank()) geminiModel = "gemini-2.5-flash";
        if (geminiEndpoint == null || geminiEndpoint.isBlank()) {
            geminiEndpoint = "https://generativelanguage.googleapis.com/v1beta/models";
        }
        if (grokModel == null || grokModel.isBlank()) grokModel = "grok-3-mini";
        if (grokEndpoint == null || grokEndpoint.isBlank()) {
            grokEndpoint = "https://api.x.ai/v1/chat/completions";
        }
        if (whisperEndpoint == null || whisperEndpoint.isBlank()) {
            whisperEndpoint = "https://api.openai.com/v1/audio/transcriptions";
        }
        if (whisperModel == null || whisperModel.isBlank()) whisperModel = "whisper-1";
        llmTimeoutMs = Math.max(1500, Math.min(15000, llmTimeoutMs));
        interrogationDurationSeconds = Math.max(8, Math.min(90, interrogationDurationSeconds));
        followUpDurationSeconds = Math.max(6, Math.min(60, followUpDurationSeconds));
        voiceSilenceMs = Math.max(400, Math.min(3000, voiceSilenceMs));
        voiceMaxSeconds = Math.max(3, Math.min(15, voiceMaxSeconds));
        voiceMinRms = Math.max(100, Math.min(5000, voiceMinRms));
        detectionRadius = Math.max(6.0, Math.min(32.0, detectionRadius));
        houseScanRadius = Math.max(24, Math.min(192, houseScanRadius));
        maxTargetsPerShift = Math.max(1, Math.min(20, maxTargetsPerShift));
        golemSearchRadius = Math.max(12.0, Math.min(96.0, golemSearchRadius));
        escapeDistance = Math.max(5.0, Math.min(24.0, escapeDistance));
    }

    public String resolveGeminiApiKey() {
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            return geminiApiKey.trim();
        }
        String env = System.getenv("GEMINI_API_KEY");
        return env == null ? "" : env.trim();
    }

    public String resolveGrokApiKey() {
        if (grokApiKey != null && !grokApiKey.isBlank()) {
            return grokApiKey.trim();
        }
        String env = System.getenv("XAI_API_KEY");
        if (env == null || env.isBlank()) {
            env = System.getenv("GROK_API_KEY");
        }
        return env == null ? "" : env.trim();
    }

    public String resolveWhisperApiKey() {
        if (whisperApiKey != null && !whisperApiKey.isBlank()) {
            return whisperApiKey.trim();
        }
        String env = System.getenv("OPENAI_API_KEY");
        return env == null ? "" : env.trim();
    }

    public boolean isRussian() {
        return !language.toLowerCase().startsWith("en");
    }
}

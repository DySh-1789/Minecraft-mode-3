package com.santasneak.compat.voicechat;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.santasneak.SantaSneakMod;
import com.santasneak.config.ModConfig;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/**
 * Transcribes captured 16kHz WAV speech from Simple Voice Chat into text using
 * Gemini multimodal audio API or an OpenAI Whisper-compatible endpoint.
 */
public final class VoiceSttService {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public static Optional<String> transcribe(byte[] wavBytes) {
        if (wavBytes == null || wavBytes.length < 1600) {
            return Optional.empty();
        }
        ModConfig cfg = ModConfig.get();
        ModConfig.VoiceSttMode mode = cfg.voiceSttMode;
        if (mode == ModConfig.VoiceSttMode.DISABLED) {
            return Optional.empty();
        }

        boolean tryGemini = mode == ModConfig.VoiceSttMode.GEMINI
                || (mode == ModConfig.VoiceSttMode.AUTO && !cfg.resolveGeminiApiKey().isBlank());
        boolean tryWhisper = mode == ModConfig.VoiceSttMode.WHISPER_API
                || (mode == ModConfig.VoiceSttMode.AUTO && !cfg.resolveWhisperApiKey().isBlank());

        if (tryGemini) {
            try {
                return transcribeWithGemini(wavBytes, cfg);
            } catch (Exception e) {
                SantaSneakMod.LOGGER.warn("Gemini STT failed ({}){}", e.getMessage(),
                        tryWhisper ? ", falling back to Whisper API" : "");
            }
        }
        if (tryWhisper) {
            try {
                return transcribeWithWhisper(wavBytes, cfg);
            } catch (Exception e) {
                SantaSneakMod.LOGGER.warn("Whisper STT transcription failed: {}", e.getMessage());
            }
        }
        return Optional.empty();
    }

    private static Optional<String> transcribeWithGemini(byte[] wavBytes, ModConfig cfg) throws Exception {
        String apiKey = cfg.resolveGeminiApiKey();
        if (apiKey.isBlank()) {
            return Optional.empty();
        }
        String endpoint = cfg.geminiEndpoint.replaceAll("/+$", "");
        String url = endpoint + "/" + cfg.geminiModel + ":generateContent?key="
                + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);

        String langHint = cfg.isRussian() ? "Russian or English" : "English or Russian";
        JsonObject promptPart = new JsonObject();
        promptPart.addProperty("text", "Transcribe this short spoken Minecraft voice clip accurately (" + langHint + "). Output ONLY the spoken transcript text with no quotes or extra commentary. If silent or unintelligible, output empty text.");

        JsonObject inlineData = new JsonObject();
        inlineData.addProperty("mimeType", "audio/wav");
        inlineData.addProperty("data", Base64.getEncoder().encodeToString(wavBytes));
        JsonObject audioPart = new JsonObject();
        audioPart.add("inlineData", inlineData);

        JsonArray parts = new JsonArray();
        parts.add(promptPart);
        parts.add(audioPart);
        JsonObject content = new JsonObject();
        content.add("parts", parts);
        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject body = new JsonObject();
        body.add("contents", contents);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(Math.max(4000, cfg.llmTimeoutMs + 2500)))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new IllegalStateException("Gemini STT HTTP " + resp.statusCode());
        }
        JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
        JsonArray candidates = root.getAsJsonArray("candidates");
        if (candidates == null || candidates.isEmpty()) return Optional.empty();
        JsonArray respParts = candidates.get(0).getAsJsonObject().getAsJsonObject("content").getAsJsonArray("parts");
        if (respParts == null || respParts.isEmpty()) return Optional.empty();
        String text = respParts.get(0).getAsJsonObject().get("text").getAsString().trim();
        return text.isEmpty() ? Optional.empty() : Optional.of(text);
    }

    private static Optional<String> transcribeWithWhisper(byte[] wavBytes, ModConfig cfg) throws Exception {
        String apiKey = cfg.resolveWhisperApiKey();
        if (apiKey.isBlank()) {
            return Optional.empty();
        }
        String boundary = "----SantaSneakBoundary" + UUID.randomUUID().toString().replace("-", "");
        byte[] part1 = ("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"model\"\r\n\r\n"
                + cfg.whisperModel + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"language\"\r\n\r\n"
                + (cfg.isRussian() ? "ru" : "en") + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"excuse.wav\"\r\n"
                + "Content-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] part2 = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);

        byte[] payload = new byte[part1.length + wavBytes.length + part2.length];
        System.arraycopy(part1, 0, payload, 0, part1.length);
        System.arraycopy(wavBytes, 0, payload, part1.length, wavBytes.length);
        System.arraycopy(part2, 0, payload, part1.length + wavBytes.length, part2.length);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(cfg.whisperEndpoint))
                .timeout(Duration.ofMillis(Math.max(4000, cfg.llmTimeoutMs + 2500)))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(payload))
                .build();

        HttpResponse<String> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new IllegalStateException("Whisper STT HTTP " + resp.statusCode());
        }
        JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
        String text = root.has("text") ? root.get("text").getAsString().trim() : "";
        return text.isEmpty() ? Optional.empty() : Optional.of(text);
    }

    private VoiceSttService() {}
}

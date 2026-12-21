package com.santasneak.interrogation;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.santasneak.SantaSneakMod;
import com.santasneak.config.ModConfig;

import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;

public class GeminiExcuseEvaluator implements ExcuseEvaluator {
    private final HttpClient client = LlmPromptHelper.createClient();

    @Override
    public String name() {
        return "gemini";
    }

    public boolean isAvailable() {
        return !ModConfig.get().resolveGeminiApiKey().isBlank();
    }

    @Override
    public ExcuseResult evaluate(String excuseText, InterrogationContext context) {
        ModConfig cfg = ModConfig.get();
        String apiKey = cfg.resolveGeminiApiKey();
        if (apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured");
        }

        String endpoint = cfg.geminiEndpoint.replaceAll("/+$", "");
        String url = endpoint + "/" + cfg.geminiModel + ":generateContent?key="
                + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);

        JsonObject sysPart = new JsonObject();
        sysPart.addProperty("text", LlmPromptHelper.buildSystemPrompt(context));
        JsonObject sysInstruction = new JsonObject();
        JsonArray sysParts = new JsonArray();
        sysParts.add(sysPart);
        sysInstruction.add("parts", sysParts);

        JsonObject userPart = new JsonObject();
        userPart.addProperty("text", LlmPromptHelper.buildUserPrompt(excuseText, context));
        JsonArray userParts = new JsonArray();
        userParts.add(userPart);
        JsonObject userContent = new JsonObject();
        userContent.addProperty("role", "user");
        userContent.add("parts", userParts);
        JsonArray contents = new JsonArray();
        contents.add(userContent);

        JsonObject genConfig = new JsonObject();
        genConfig.addProperty("temperature", 0.65);
        genConfig.addProperty("responseMimeType", "application/json");

        JsonObject body = new JsonObject();
        body.add("systemInstruction", sysInstruction);
        body.add("contents", contents);
        body.add("generationConfig", genConfig);

        try {
            String raw = LlmPromptHelper.postJson(client, url, null, null, body, cfg.llmTimeoutMs);
            String text = LlmPromptHelper.extractGeminiText(raw);
            return LlmPromptHelper.parseJsonResult(text, context, name());
        } catch (Exception e) {
            SantaSneakMod.LOGGER.warn("Gemini excuse evaluation failed: {}", e.getMessage());
            throw new RuntimeException("Gemini API error: " + e.getMessage(), e);
        }
    }
}

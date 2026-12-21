package com.santasneak.interrogation;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.santasneak.SantaSneakMod;
import com.santasneak.config.ModConfig;

import java.net.http.HttpClient;

public class GrokExcuseEvaluator implements ExcuseEvaluator {
    private final HttpClient client = LlmPromptHelper.createClient();

    @Override
    public String name() {
        return "grok";
    }

    public boolean isAvailable() {
        return !ModConfig.get().resolveGrokApiKey().isBlank();
    }

    @Override
    public ExcuseResult evaluate(String excuseText, InterrogationContext context) {
        ModConfig cfg = ModConfig.get();
        String apiKey = cfg.resolveGrokApiKey();
        if (apiKey.isBlank()) {
            throw new IllegalStateException("XAI_API_KEY / GROK_API_KEY is not configured");
        }

        JsonObject sysMsg = new JsonObject();
        sysMsg.addProperty("role", "system");
        sysMsg.addProperty("content", LlmPromptHelper.buildSystemPrompt(context));

        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", LlmPromptHelper.buildUserPrompt(excuseText, context));

        JsonArray messages = new JsonArray();
        messages.add(sysMsg);
        messages.add(userMsg);

        JsonObject body = new JsonObject();
        body.addProperty("model", cfg.grokModel);
        body.add("messages", messages);
        body.addProperty("temperature", 0.65);

        try {
            String raw = LlmPromptHelper.postJson(
                    client,
                    cfg.grokEndpoint,
                    "Authorization",
                    "Bearer " + apiKey,
                    body,
                    cfg.llmTimeoutMs
            );
            String text = LlmPromptHelper.extractOpenAiText(raw);
            return LlmPromptHelper.parseJsonResult(text, context, name());
        } catch (Exception e) {
            SantaSneakMod.LOGGER.warn("Grok excuse evaluation failed: {}", e.getMessage());
            throw new RuntimeException("Grok API error: " + e.getMessage(), e);
        }
    }
}

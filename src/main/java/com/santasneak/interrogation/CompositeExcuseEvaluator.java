package com.santasneak.interrogation;

import com.santasneak.SantaSneakMod;
import com.santasneak.config.ModConfig;

/**
 * Chooses between Gemini API, Grok API, and the offline Local evaluator based on ModConfig,
 * always falling back cleanly to LocalExcuseEvaluator on network/key failures so gameplay never stalls.
 */
public class CompositeExcuseEvaluator implements ExcuseEvaluator {
    private final LocalExcuseEvaluator local = new LocalExcuseEvaluator();
    private final GeminiExcuseEvaluator gemini = new GeminiExcuseEvaluator();
    private final GrokExcuseEvaluator grok = new GrokExcuseEvaluator();

    @Override
    public String name() {
        return ModConfig.get().excuseMode.name().toLowerCase();
    }

    public String activeProviderLabel() {
        ModConfig.ExcuseProviderMode mode = ModConfig.get().excuseMode;
        return switch (mode) {
            case GEMINI -> gemini.isAvailable() ? "gemini" : "local (no gemini key)";
            case GROK -> grok.isAvailable() ? "grok" : "local (no grok key)";
            case AUTO -> {
                if (gemini.isAvailable()) yield "gemini";
                if (grok.isAvailable()) yield "grok";
                yield "local";
            }
            case LOCAL -> "local";
        };
    }

    @Override
    public ExcuseResult evaluate(String excuseText, InterrogationContext context) {
        ModConfig.ExcuseProviderMode mode = ModConfig.get().excuseMode;
        try {
            return switch (mode) {
                case GEMINI -> gemini.isAvailable() ? gemini.evaluate(excuseText, context) : local.evaluate(excuseText, context);
                case GROK -> grok.isAvailable() ? grok.evaluate(excuseText, context) : local.evaluate(excuseText, context);
                case AUTO -> {
                    if (gemini.isAvailable()) yield gemini.evaluate(excuseText, context);
                    if (grok.isAvailable()) yield grok.evaluate(excuseText, context);
                    yield local.evaluate(excuseText, context);
                }
                case LOCAL -> local.evaluate(excuseText, context);
            };
        } catch (Exception e) {
            SantaSneakMod.LOGGER.warn("Falling back to LocalExcuseEvaluator after {} failure: {}", mode, e.getMessage());
            ExcuseResult fallback = local.evaluate(excuseText, context);
            return new ExcuseResult(fallback.verdict(), fallback.score(), fallback.npcReply(), "local-fallback");
        }
    }
}

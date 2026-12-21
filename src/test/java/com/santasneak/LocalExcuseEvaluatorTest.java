package com.santasneak;

import com.santasneak.interrogation.ExcuseResult;
import com.santasneak.interrogation.ExcuseSource;
import com.santasneak.interrogation.ExcuseVerdict;
import com.santasneak.interrogation.InterrogationContext;
import com.santasneak.interrogation.LocalExcuseEvaluator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalExcuseEvaluatorTest {
    private final LocalExcuseEvaluator evaluator = new LocalExcuseEvaluator();

    @Test
    void believesHonestSantaWithSuitAndGift() {
        InterrogationContext ctx = new InterrogationContext(
                "Steve", "Хозяин", "Кто ты?", 4, true, false, false,
                List.of(), false, true, ExcuseSource.CHAT);
        ExcuseResult res = evaluator.evaluate("Извините, тихо! Я Дед Мороз, принёс вам подарок к Новому году!", ctx);
        assertEquals(ExcuseVerdict.BELIEVED, res.verdict());
        assertTrue(res.score() >= 70);
    }

    @Test
    void rejectsThiefConfession() {
        InterrogationContext ctx = new InterrogationContext(
                "Steve", "Хозяин", "Кто ты?", 0, false, false, true,
                List.of(), false, true, ExcuseSource.CHAT);
        ExcuseResult res = evaluator.evaluate("Я вор, залез ограбить твой сундук и украсть алмазы!", ctx);
        assertEquals(ExcuseVerdict.REJECTED, res.verdict());
        assertTrue(res.score() < 40);
    }

    @Test
    void penalizesRepeatedExcuse() {
        String excuse = "Простите, я Санта принёс подарок";
        InterrogationContext ctx = new InterrogationContext(
                "Steve", "Хозяин", "Кто ты?", 4, true, false, false,
                List.of(excuse), false, true, ExcuseSource.CHAT);
        ExcuseResult res = evaluator.evaluate(excuse, ctx);
        assertNotEquals(ExcuseVerdict.BELIEVED, res.verdict());
    }

    @Test
    void neverReturnsSkepticalOnFollowUp() {
        InterrogationContext ctx = new InterrogationContext(
                "Steve", "Хозяин", "Докажи!", 0, false, false, false,
                List.of(), true, true, ExcuseSource.VOICE);
        ExcuseResult res = evaluator.evaluate("Ну я случайно зашёл погреться", ctx);
        assertNotEquals(ExcuseVerdict.SKEPTICAL, res.verdict());
    }

    @Test
    void rejectsSilence() {
        InterrogationContext ctx = new InterrogationContext(
                "Steve", "Homeowner", "Who?", 4, true, false, false,
                List.of(), false, false, ExcuseSource.CHAT);
        ExcuseResult res = evaluator.evaluate("   ", ctx);
        assertEquals(ExcuseVerdict.REJECTED, res.verdict());
        assertEquals(0, res.score());
    }

    @Test
    void doesNotTriggerThiefPenaltyOnInnocentSubstrings() {
        InterrogationContext ruCtx = new InterrogationContext(
                "Steve", "Хозяин", "Кто ты?", 4, true, false, false,
                List.of(), false, true, ExcuseSource.CHAT);
        ExcuseResult ruRes = evaluator.evaluate(
                "Извините, я Санта, зашёл во двор с подарком, говорю тихо!", ruCtx);
        assertEquals(ExcuseVerdict.BELIEVED, ruRes.verdict());

        InterrogationContext enCtx = new InterrogationContext(
                "Steve", "Homeowner", "Who?", 4, true, false, false,
                List.of(), false, false, ExcuseSource.CHAT);
        ExcuseResult enRes = evaluator.evaluate(
                "Sorry, no problem! I am Santa Claus with a Christmas gift!", enCtx);
        assertEquals(ExcuseVerdict.BELIEVED, enRes.verdict());
    }
}

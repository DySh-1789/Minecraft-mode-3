package com.santasneak;

import com.santasneak.interrogation.TextNormalizer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextNormalizerTest {
    @Test
    void normalizesRussianYoAndPunctuation() {
        assertEquals("я принес подарок под елку", TextNormalizer.normalize("Я принёс подарок, под ёлку!!!"));
    }

    @Test
    void tokenizesCleanly() {
        assertEquals(List.of("santa", "brought", "gifts"), TextNormalizer.tokenize("Santa, brought gifts!"));
    }

    @Test
    void detectsRepeatedSimilarity() {
        double sim = TextNormalizer.jaccardSimilarity(
                "Извините, я Дед Мороз принёс подарок",
                "извините я дед мороз принес подарок"
        );
        assertEquals(1.0, sim, 1e-6);
        assertTrue(TextNormalizer.jaccardSimilarity("Я санта принес подарок", "Я не вор а курьер") < 0.6);
    }
}

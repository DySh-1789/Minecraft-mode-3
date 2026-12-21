package com.santasneak;

import com.santasneak.stealth.StealthMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StealthMathTest {
    @Test
    void detectsFovForwardAndRejectsBehind() {
        // yaw 0 looks along +Z in Minecraft
        assertTrue(StealthMath.isWithinFov(0f, 0.0, 5.0, 60.0));
        assertFalse(StealthMath.isWithinFov(0f, 0.0, -5.0, 60.0));
        // yaw -90 looks along +X
        assertTrue(StealthMath.isWithinFov(-90f, 6.0, 0.0, 45.0));
        assertFalse(StealthMath.isWithinFov(-90f, -6.0, 0.0, 45.0));
    }

    @Test
    void sneakingDarknessAndSuitLowerSuspicionRate() {
        float loud = StealthMath.computeSuspicionRate(4.0, 14.0, 15, false, 0, false);
        float sneaky = StealthMath.computeSuspicionRate(4.0, 14.0, 2, true, 4, false);
        float sleeping = StealthMath.computeSuspicionRate(4.0, 14.0, 2, true, 4, true);
        assertTrue(sneaky < loud * 0.25f);
        assertTrue(sleeping < sneaky);
    }

    @Test
    void noiseAttenuatesWithDistanceAndBoots() {
        assertEquals(0.0f, StealthMath.computeNoiseImpact(12.0, 10.0, 0.5f, 0), 1e-6f);
        float bare = StealthMath.computeNoiseImpact(5.0, 10.0, 0.6f, 0);
        float santa = StealthMath.computeNoiseImpact(5.0, 10.0, 0.6f, 4);
        assertTrue(santa < bare);
    }
}

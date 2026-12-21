package com.santasneak.stealth;

/**
 * Pure stealth math helpers decoupled from Minecraft classes so they can be unit-tested with JUnit.
 */
public final class StealthMath {
    /**
     * Computes whether a target point is within an observer's horizontal FOV cone.
     *
     * @param yawDegrees    observer head yaw in degrees (Minecraft convention: 0 = +Z, -90 = +X, 90 = -X, 180 = -Z)
     * @param dx            targetX - observerX
     * @param dz            targetZ - observerZ
     * @param halfFovDeg    half field-of-view angle in degrees (e.g. 55 deg for 110 deg cone)
     */
    public static boolean isWithinFov(float yawDegrees, double dx, double dz, double halfFovDeg) {
        double distSq = dx * dx + dz * dz;
        if (distSq < 1.0e-4) {
            return true;
        }
        double dist = Math.sqrt(distSq);
        double rad = Math.toRadians(yawDegrees);
        double lookX = -Math.sin(rad);
        double lookZ = Math.cos(rad);
        double dot = (lookX * dx + lookZ * dz) / dist;
        double cosThreshold = Math.cos(Math.toRadians(halfFovDeg));
        return dot >= cosThreshold;
    }

    /**
     * Computes per-second suspicion gain based on distance, light level, crouching, Santa disguise, and sleeping state.
     */
    public static float computeSuspicionRate(
            double distance,
            double maxRadius,
            int blockLightLevel,
            boolean sneaking,
            int santaArmorPieces,
            boolean sleeping
    ) {
        if (distance >= maxRadius || maxRadius <= 0.1) {
            return 0.0f;
        }
        double distFactor = 1.0 - (distance / maxRadius);
        double base = 0.25 + 1.15 * distFactor * distFactor;

        double lightFactor;
        if (blockLightLevel <= 4) {
            lightFactor = 0.50;
        } else if (blockLightLevel <= 8) {
            lightFactor = 0.85;
        } else if (blockLightLevel <= 11) {
            lightFactor = 1.10;
        } else {
            lightFactor = 1.35;
        }

        double poseFactor = sneaking ? 0.45 : 1.0;
        double disguiseFactor = santaArmorPieces >= 4 ? 0.72 : (santaArmorPieces >= 2 ? 0.86 : 1.0);
        double sleepFactor = sleeping ? 0.22 : 1.0;

        return (float) (base * lightFactor * poseFactor * disguiseFactor * sleepFactor);
    }

    /**
     * Computes linear distance attenuation for noise events.
     */
    public static float computeNoiseImpact(double distance, double radius, float baseStrength, int santaArmorPieces) {
        if (distance >= radius || radius <= 0.1) {
            return 0.0f;
        }
        double falloff = 1.0 - (distance / radius);
        double bootReduction = santaArmorPieces >= 4 ? 0.65 : (santaArmorPieces >= 2 ? 0.82 : 1.0);
        return (float) (baseStrength * falloff * bootReduction);
    }

    private StealthMath() {}
}

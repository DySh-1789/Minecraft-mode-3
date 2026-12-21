package com.santasneak.game;

import com.santasneak.registry.ModItems;
import com.santasneak.stealth.StealthManager;
import com.santasneak.stealth.StealthMath;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NoiseManager {
    private static final Map<UUID, Float> PLAYER_NOISE_HUD = new ConcurrentHashMap<>();

    public static void emitNoise(ServerWorld world, ServerPlayerEntity player, Vec3d pos,
                                 double radius, float baseStrength, String reason) {
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        int armorPieces = ModItems.countSantaArmorPieces(player);
        float effectiveLevel = Math.min(1.0f, baseStrength * (armorPieces >= 4 ? 0.65f : (armorPieces >= 2 ? 0.82f : 1.0f)));
        PLAYER_NOISE_HUD.merge(player.getUuid(), effectiveLevel, Math::max);

        Box box = new Box(pos.x - radius, pos.y - radius * 0.6, pos.z - radius,
                pos.x + radius, pos.y + radius * 0.6, pos.z + radius);
        List<VillagerEntity> villagers = world.getEntitiesByClass(VillagerEntity.class, box, VillagerEntity::isAlive);
        for (VillagerEntity villager : villagers) {
            double dist = villager.getPos().distanceTo(pos);
            float impact = StealthMath.computeNoiseImpact(dist, radius, baseStrength, armorPieces);
            if (impact > 0.04f) {
                StealthManager.addNoiseSuspicion(world, player, villager, impact);
            }
        }
    }

    public static void tickDecay() {
        PLAYER_NOISE_HUD.replaceAll((uuid, val) -> Math.max(0.0f, val - 0.035f));
    }

    public static float getHudNoise(UUID playerId) {
        return PLAYER_NOISE_HUD.getOrDefault(playerId, 0.0f);
    }

    public static void clear(UUID playerId) {
        PLAYER_NOISE_HUD.remove(playerId);
    }

    private NoiseManager() {}
}

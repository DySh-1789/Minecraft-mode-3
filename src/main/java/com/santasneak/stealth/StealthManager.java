package com.santasneak.stealth;

import com.santasneak.compat.voicechat.VoicechatBridge;
import com.santasneak.config.ModConfig;
import com.santasneak.game.NoiseManager;
import com.santasneak.game.ShiftManager;
import com.santasneak.interrogation.InterrogationManager;
import com.santasneak.network.ModPackets;
import com.santasneak.registry.ModItems;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.RaycastContext;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class StealthManager {
    private record PairKey(UUID playerId, UUID villagerId) {}

    private static final Map<PairKey, Float> SUSPICION = new ConcurrentHashMap<>();
    private static final Map<PairKey, Long> IGNORE_UNTIL_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> PLAYER_MAX_SUSPICION = new ConcurrentHashMap<>();
    private static final Set<UUID> HUD_ACTIVE_PLAYERS = ConcurrentHashMap.newKeySet();

    private static int tickCounter = 0;

    public static void tick(MinecraftServer server) {
        tickCounter++;
        NoiseManager.tickDecay();

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerWorld world = player.getServerWorld();
            long now = world.getTime();
            UUID pid = player.getUuid();

            if (!player.isCreative() && !player.isSpectator() && ShiftManager.hasActiveShift(player)) {
                if (player.isSprinting() && player.isOnGround() && tickCounter % 8 == 0) {
                    NoiseManager.emitNoise(world, player, player.getPos(), 9.0, 0.22f, "sprint");
                }
                if (tickCounter % 4 == 0) {
                    updateSightDetection(world, player, now);
                }
            }

            if (tickCounter % 4 == 0) {
                float maxSusp = PLAYER_MAX_SUSPICION.getOrDefault(pid, 0.0f);
                var shiftOpt = ShiftManager.getShift(pid);
                boolean shiftActive = shiftOpt.isPresent();
                int delivered = shiftOpt.map(s -> s.getDeliveredCount()).orElse(0);
                int total = shiftOpt.map(s -> s.getTotalTargets()).orElse(0);
                int score = shiftOpt.map(s -> s.getScore()).orElse(0);
                boolean caught = InterrogationManager.isInInterrogation(pid);
                boolean voiceOk = VoicechatBridge.isPlayerConnected(pid);

                if (shiftActive || caught || maxSusp > 0.01f) {
                    HUD_ACTIVE_PLAYERS.add(pid);
                    ModPackets.sendStealthHud(player, shiftActive, maxSusp,
                            NoiseManager.getHudNoise(pid),
                            delivered, total, score, caught, voiceOk);
                } else if (HUD_ACTIVE_PLAYERS.remove(pid)) {
                    // Explicit clear packet so client hides HUD and stops snowfall cleanly
                    ModPackets.sendStealthHud(player, false, 0.0f, 0.0f, 0, 0, 0, false, voiceOk);
                }
            }
        }

        // Decay suspicion entries gently
        if (tickCounter % 4 == 0) {
            Iterator<Map.Entry<PairKey, Float>> it = SUSPICION.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<PairKey, Float> entry = it.next();
                float next = Math.max(0.0f, entry.getValue() - 0.03f);
                if (next <= 0.001f) {
                    it.remove();
                } else {
                    entry.setValue(next);
                }
            }
            recomputeMaxSuspicion();
        }

        // Prune expired ignore cooldown entries periodically to avoid unbounded map growth
        if (tickCounter % 200 == 0) {
            long overworldTime = server.getOverworld().getTime();
            IGNORE_UNTIL_TICK.entrySet().removeIf(e -> e.getValue() <= overworldTime);
        }
    }

    private static int computeEffectiveLight(ServerWorld world, BlockPos pos) {
        int blockLight = world.getLightLevel(LightType.BLOCK, pos);
        int skyLight = Math.max(0, world.getLightLevel(LightType.SKY, pos) - world.getAmbientDarkness());
        return Math.max(blockLight, skyLight);
    }

    private static void updateSightDetection(ServerWorld world, ServerPlayerEntity player, long now) {
        if (InterrogationManager.isInInterrogation(player.getUuid())) {
            return;
        }
        double radius = ModConfig.get().detectionRadius;
        Box box = player.getBoundingBox().expand(radius, 6.0, radius);
        List<VillagerEntity> villagers = world.getEntitiesByClass(VillagerEntity.class, box, VillagerEntity::isAlive);

        int lightLevel = computeEffectiveLight(world, player.getBlockPos());
        int armorPieces = ModItems.countSantaArmorPieces(player);

        for (VillagerEntity villager : villagers) {
            if (InterrogationManager.isVillagerInterrogating(villager.getUuid())) {
                continue;
            }
            PairKey key = new PairKey(player.getUuid(), villager.getUuid());
            if (IGNORE_UNTIL_TICK.getOrDefault(key, 0L) > now) {
                continue;
            }
            double dist = villager.distanceTo(player);
            if (dist >= radius) continue;

            boolean sleeping = villager.isSleeping();
            double dx = player.getX() - villager.getX();
            double dz = player.getZ() - villager.getZ();
            double halfFov = sleeping ? 40.0 : 62.0;

            boolean sees = StealthMath.isWithinFov(villager.getHeadYaw(), dx, dz, halfFov)
                    && hasLineOfSight(world, villager, player);

            // Also very close un-sneaked bumping behind a villager wakes them
            if (!sees && dist < 2.3 && !player.isSneaking()) {
                sees = true;
            }

            if (sees) {
                float gainPerSec = StealthMath.computeSuspicionRate(
                        dist, radius, lightLevel, player.isSneaking(), armorPieces, sleeping);
                float gainThisStep = gainPerSec * 0.2f; // every 4 ticks = 0.2s
                float current = SUSPICION.getOrDefault(key, 0.0f) + gainThisStep + 0.03f; // offset decay
                if (current >= 0.40f && sleeping) {
                    villager.wakeUp();
                }
                if (current >= 0.45f) {
                    villager.getLookControl().lookAt(player, 30.0f, 30.0f);
                }
                if (current >= 1.0f) {
                    SUSPICION.remove(key);
                    InterrogationManager.startInterrogation(world, player, villager);
                    break;
                } else {
                    SUSPICION.put(key, Math.min(1.0f, current));
                }
            }
        }
        recomputeMaxSuspicion();
    }

    public static void addNoiseSuspicion(ServerWorld world, ServerPlayerEntity player, VillagerEntity villager, float impact) {
        if (InterrogationManager.isInInterrogation(player.getUuid())
                || InterrogationManager.isVillagerInterrogating(villager.getUuid())) {
            return;
        }
        long now = world.getTime();
        PairKey key = new PairKey(player.getUuid(), villager.getUuid());
        if (IGNORE_UNTIL_TICK.getOrDefault(key, 0L) > now) {
            return;
        }
        if (villager.isSleeping() && impact >= 0.16f) {
            villager.wakeUp();
        }
        villager.getLookControl().lookAt(player, 30.0f, 30.0f);
        float next = Math.min(1.0f, SUSPICION.getOrDefault(key, 0.0f) + impact);
        if (next >= 1.0f && hasLineOfSight(world, villager, player)) {
            SUSPICION.remove(key);
            InterrogationManager.startInterrogation(world, player, villager);
        } else {
            SUSPICION.put(key, Math.min(0.95f, next));
        }
        recomputeMaxSuspicion();
    }

    public static void ignorePlayerTemporarily(UUID playerId, UUID villagerId, long untilTick) {
        IGNORE_UNTIL_TICK.put(new PairKey(playerId, villagerId), untilTick);
        SUSPICION.remove(new PairKey(playerId, villagerId));
        recomputeMaxSuspicion();
    }

    public static void reduceSuspicionForPlayer(ServerPlayerEntity player, float amount) {
        UUID pid = player.getUuid();
        SUSPICION.replaceAll((key, val) -> key.playerId().equals(pid) ? Math.max(0.0f, val - amount) : val);
        recomputeMaxSuspicion();
    }

    public static boolean isIgnoredByVillager(UUID playerId, UUID villagerId, long nowTick) {
        return IGNORE_UNTIL_TICK.getOrDefault(new PairKey(playerId, villagerId), 0L) > nowTick;
    }

    public static boolean isVillagerAlerted(UUID villagerId) {
        for (Map.Entry<PairKey, Float> entry : SUSPICION.entrySet()) {
            if (entry.getKey().villagerId().equals(villagerId) && entry.getValue() >= 0.35f) {
                return true;
            }
        }
        return false;
    }

    public static void clearPlayer(UUID playerId) {
        SUSPICION.keySet().removeIf(k -> k.playerId().equals(playerId));
        IGNORE_UNTIL_TICK.keySet().removeIf(k -> k.playerId().equals(playerId));
        PLAYER_MAX_SUSPICION.remove(playerId);
    }

    private static void recomputeMaxSuspicion() {
        PLAYER_MAX_SUSPICION.clear();
        for (Map.Entry<PairKey, Float> entry : SUSPICION.entrySet()) {
            PLAYER_MAX_SUSPICION.merge(entry.getKey().playerId(), entry.getValue(), Math::max);
        }
    }

    private static boolean hasLineOfSight(ServerWorld world, VillagerEntity from, ServerPlayerEntity to) {
        Vec3d start = from.getEyePos();
        Vec3d end = to.getEyePos();
        BlockHitResult result = world.raycast(new RaycastContext(
                start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, from
        ));
        return result.getType() == HitResult.Type.MISS;
    }

    private StealthManager() {}
}

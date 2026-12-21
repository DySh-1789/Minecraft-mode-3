package com.santasneak.game;

import com.santasneak.config.ModConfig;
import com.santasneak.registry.ModSounds;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enforces the chosen failure penalty: Iron Golem aggro + safe outdoor ejection outside the house.
 */
public final class PenaltyManager {
    private static final long GOLEM_SUMMON_COOLDOWN_TICKS = 20L * 60L; // prevent infinite golem farming
    private static final Map<UUID, Long> LAST_GOLEM_SUMMON_TICK = new ConcurrentHashMap<>();

    public static void applyGolemPenaltyAndEject(ServerWorld world, ServerPlayerEntity player, VillagerEntity accuser) {
        ModConfig cfg = ModConfig.get();
        boolean ru = cfg.isRussian();

        world.playSound(null, player.getBlockPos(), ModSounds.EXCUSE_REJECTED, SoundCategory.HOSTILE, 1.0f, 0.9f);

        // 1. Score & alert penalty
        ShiftManager.getShift(player.getUuid()).ifPresent(shift -> {
            shift.addScore(-75);
            shift.incrementRejected();
            for (HouseTarget t : shift.getTargets()) {
                if (t.getTreePos().isWithinDistance(accuser.getBlockPos(), 14.0)) {
                    t.setAlerted(true);
                }
            }
        });

        // 2. Eject player safely outside the house (treats snow layers & carpets as walkable air!)
        Vec3d away = player.getPos().subtract(accuser.getPos());
        if (away.horizontalLengthSquared() < 0.01) {
            away = new Vec3d(0, 0, -1);
        }
        Vec3d dir = new Vec3d(away.x, 0, away.z).normalize();
        BlockPos ejectTarget = findSafeOutdoorSpot(world, player.getBlockPos(), dir, 6);
        player.requestTeleport(ejectTarget.getX() + 0.5, ejectTarget.getY() + 0.1, ejectTarget.getZ() + 0.5);

        Vec3d push = new Vec3d(dir.x * cfg.ejectPushStrength, 0.42, dir.z * cfg.ejectPushStrength);
        player.setVelocity(push);
        player.velocityModified = true;
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));

        // 3. Aggro nearest Iron Golem (or summon a yard Guardian Golem with anti-farm cooldown)
        Box searchBox = new Box(accuser.getBlockPos()).expand(cfg.golemSearchRadius);
        List<IronGolemEntity> golems = world.getEntitiesByClass(IronGolemEntity.class, searchBox, IronGolemEntity::isAlive);
        IronGolemEntity golem = golems.stream()
                .min(Comparator.comparingDouble(g -> g.squaredDistanceTo(player)))
                .orElse(null);

        long now = world.getTime();
        long lastSummon = LAST_GOLEM_SUMMON_TICK.getOrDefault(accuser.getUuid(), -GOLEM_SUMMON_COOLDOWN_TICKS);
        if (golem == null && cfg.summonGolemIfMissing && (now - lastSummon) >= GOLEM_SUMMON_COOLDOWN_TICKS) {
            BlockPos spawnPos = findSafeOutdoorSpot(world, ejectTarget, dir.multiply(-1.0), 3);
            golem = EntityType.IRON_GOLEM.create(world);
            if (golem != null) {
                golem.refreshPositionAndAngles(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5, 0f, 0f);
                golem.setCustomName(Text.literal(ru ? "Охранник двора" : "Yard Guard Golem"));
                golem.setCustomNameVisible(false);
                world.spawnEntity(golem);
                LAST_GOLEM_SUMMON_TICK.put(accuser.getUuid(), now);
            }
        }

        if (golem != null) {
            golem.setPlayerCreated(false);
            golem.setAngryAt(player.getUuid());
            golem.setAngerTime(20 * 25);
            golem.setTarget(player);
        }

        player.sendMessage(Text.literal(ru
                ? "§c§l[ПОЙМАН!] §fВас вышвырнули из дома и позвали железного голема! §7(-75 очков)"
                : "§c§l[BUSTED!] §fYou were thrown out and the Iron Golem is angry! §7(-75 pts)"), false);
    }

    private static BlockPos findSafeOutdoorSpot(ServerWorld world, BlockPos origin, Vec3d dir, int startDist) {
        for (int dist = startDist; dist <= startDist + 6; dist++) {
            int x = origin.getX() + (int) Math.round(dir.x * dist);
            int z = origin.getZ() + (int) Math.round(dir.z * dist);
            int startY = Math.min(world.getTopY() - 2, origin.getY() + 4);
            for (int y = startY; y >= origin.getY() - 4; y--) {
                BlockPos candidate = new BlockPos(x, y, z);
                BlockState body = world.getBlockState(candidate);
                BlockState head = world.getBlockState(candidate.up());
                BlockState floor = world.getBlockState(candidate.down());

                boolean bodyPassable = body.getCollisionShape(world, candidate).isEmpty()
                        && !body.isOf(Blocks.WATER) && !body.isOf(Blocks.LAVA);
                boolean headPassable = head.getCollisionShape(world, candidate.up()).isEmpty()
                        && !head.isOf(Blocks.LAVA);
                boolean solidFloor = !floor.getCollisionShape(world, candidate.down()).isEmpty()
                        && !floor.isOf(Blocks.WATER) && !floor.isOf(Blocks.LAVA);

                if (bodyPassable && headPassable && solidFloor) {
                    return candidate;
                }
            }
        }
        return origin.add((int) Math.round(dir.x * startDist), 1, (int) Math.round(dir.z * startDist));
    }

    private PenaltyManager() {}
}

package com.santasneak.game;

import com.santasneak.registry.ModBlocks;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Finds festive chimney houses and regular village houses (beds/trees) around a player
 * to populate shift gift targets.
 */
public final class HouseScanner {
    public static List<HouseTarget> scanNearbyHouses(ServerWorld world, BlockPos center, int radius, int maxTargets) {
        List<BlockPos> discoveredTrees = new ArrayList<>();

        // 1. Scan loaded chunks for custom Christmas Tree blocks first (priority targets!)
        int minX = center.getX() - radius;
        int maxX = center.getX() + radius;
        int minZ = center.getZ() - radius;
        int maxZ = center.getZ() + radius;
        int minY = Math.max(world.getBottomY(), center.getY() - 24);
        int maxY = Math.min(world.getTopY() - 1, center.getY() + 28);

        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x += 2) {
            for (int z = minZ; z <= maxZ; z += 2) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                for (int dx = 0; dx <= 1; dx++) {
                    for (int dz = 0; dz <= 1; dz++) {
                        int wx = x + dx;
                        int wz = z + dz;
                        for (int y = minY; y <= maxY; y++) {
                            m.set(wx, y, wz);
                            if (world.getBlockState(m).isOf(ModBlocks.CHRISTMAS_TREE)) {
                                BlockPos treePos = m.toImmutable();
                                if (isFarEnoughFromAll(treePos, discoveredTrees, 6.0)) {
                                    discoveredTrees.add(treePos);
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Also discover ordinary village beds via POI so vanilla villages work seamlessly too!
        List<BlockPos> beds = world.getPointOfInterestStorage()
                .getInCircle(
                        entry -> entry.matchesKey(PointOfInterestTypes.HOME),
                        center,
                        radius,
                        PointOfInterestStorage.OccupationStatus.ANY
                )
                .map(poi -> poi.getPos().toImmutable())
                .sorted(Comparator.comparingDouble(p -> p.getSquaredDistance(center)))
                .toList();

        List<HouseTarget> targets = new ArrayList<>();
        for (BlockPos treePos : discoveredTrees) {
            if (targets.size() >= maxTargets) break;
            BlockPos nearestBed = findNearestBed(beds, treePos, 10.0);
            UUID owner = findNearestVillagerId(world, treePos, 12.0);
            targets.add(new HouseTarget(treePos, nearestBed != null ? nearestBed : treePos, owner));
        }

        for (BlockPos bedPos : beds) {
            if (targets.size() >= maxTargets) break;
            if (!isFarEnoughFromTargets(bedPos, targets, 8.0)) continue;
            // Place a glowing festive tree marker beside unoccupied spot next to the bed if none exists
            BlockPos treeSpot = findSafeTreeSpot(world, bedPos);
            if (world.getBlockState(treeSpot).isAir() && !world.getBlockState(treeSpot.down()).isAir()) {
                world.setBlockState(treeSpot, ModBlocks.CHRISTMAS_TREE.getDefaultState(), 3);
            }
            UUID owner = findNearestVillagerId(world, bedPos, 12.0);
            targets.add(new HouseTarget(treeSpot, bedPos, owner));
        }

        targets.sort(Comparator.comparingDouble(t -> t.getTreePos().getSquaredDistance(center)));
        return targets;
    }

    private static BlockPos findSafeTreeSpot(ServerWorld world, BlockPos bedPos) {
        BlockPos[] offsets = new BlockPos[]{
                bedPos.east(2), bedPos.west(2), bedPos.north(2), bedPos.south(2),
                bedPos.east(), bedPos.west(), bedPos.north(), bedPos.south()
        };
        for (BlockPos pos : offsets) {
            if (world.getBlockState(pos).isAir() && world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
                return pos;
            }
        }
        return bedPos;
    }

    private static BlockPos findNearestBed(List<BlockPos> beds, BlockPos target, double maxDist) {
        double maxSq = maxDist * maxDist;
        BlockPos best = null;
        double bestSq = maxSq;
        for (BlockPos b : beds) {
            double d = b.getSquaredDistance(target);
            if (d <= bestSq) {
                bestSq = d;
                best = b;
            }
        }
        return best;
    }

    private static UUID findNearestVillagerId(ServerWorld world, BlockPos pos, double radius) {
        Box box = new Box(pos).expand(radius);
        List<VillagerEntity> villagers = world.getEntitiesByClass(VillagerEntity.class, box, v -> v.isAlive());
        return villagers.stream()
                .min(Comparator.comparingDouble(v -> v.squaredDistanceTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)))
                .map(VillagerEntity::getUuid)
                .orElse(null);
    }

    private static boolean isFarEnoughFromAll(BlockPos pos, List<BlockPos> list, double minDist) {
        double sq = minDist * minDist;
        for (BlockPos p : list) {
            if (p.getSquaredDistance(pos) < sq) return false;
        }
        return true;
    }

    private static boolean isFarEnoughFromTargets(BlockPos pos, List<HouseTarget> targets, double minDist) {
        double sq = minDist * minDist;
        for (HouseTarget t : targets) {
            if (t.getBedPos().getSquaredDistance(pos) < sq || t.getTreePos().getSquaredDistance(pos) < sq) {
                return false;
            }
        }
        return true;
    }

    private HouseScanner() {}
}

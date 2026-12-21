package com.santasneak.game;

import com.santasneak.registry.ModBlocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Fast ChunkSection-palette scanner finding modified festive chimney houses (Christmas Trees)
 * and vanilla village beds without lagging the main thread or modifying player-built rooms.
 */
public final class HouseScanner {
    public static List<HouseTarget> scanNearbyHouses(ServerWorld world, BlockPos center, int radius, int maxTargets) {
        List<BlockPos> discoveredTrees = new ArrayList<>();
        double radiusSq = (double) radius * (double) radius;

        int minChunkX = (center.getX() - radius) >> 4;
        int maxChunkX = (center.getX() + radius) >> 4;
        int minChunkZ = (center.getZ() - radius) >> 4;
        int maxChunkZ = (center.getZ() + radius) >> 4;

        // 1. Scan loaded chunk sections via fast palette pre-check (skips sections with no Christmas Tree!)
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!world.isChunkLoaded(cx, cz)) continue;
                WorldChunk chunk = world.getChunk(cx, cz);
                ChunkSection[] sections = chunk.getSectionArray();
                int bottomSectionCoord = chunk.getBottomSectionCoord();
                int baseX = cx << 4;
                int baseZ = cz << 4;

                for (int si = 0; si < sections.length; si++) {
                    ChunkSection section = sections[si];
                    if (section == null || section.isEmpty()) continue;
                    if (!section.hasAny(state -> state.isOf(ModBlocks.CHRISTMAS_TREE))) continue;

                    int baseY = (bottomSectionCoord + si) << 4;
                    for (int lx = 0; lx < 16; lx++) {
                        for (int ly = 0; ly < 16; ly++) {
                            for (int lz = 0; lz < 16; lz++) {
                                if (section.getBlockState(lx, ly, lz).isOf(ModBlocks.CHRISTMAS_TREE)) {
                                    BlockPos pos = new BlockPos(baseX + lx, baseY + ly, baseZ + lz);
                                    if (pos.getSquaredDistance(center) <= radiusSq
                                            && isFarEnoughFromAll(pos, discoveredTrees, 6.0)) {
                                        discoveredTrees.add(pos);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Discover ordinary village beds via POI (without permanently mutating player bases)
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

        discoveredTrees.sort(Comparator.comparingDouble(p -> p.getSquaredDistance(center)));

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
            UUID owner = findNearestVillagerId(world, bedPos, 12.0);
            targets.add(new HouseTarget(bedPos, bedPos, owner));
        }

        targets.sort(Comparator.comparingDouble(t -> t.getTreePos().getSquaredDistance(center)));
        return targets;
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
        List<VillagerEntity> villagers = world.getEntitiesByClass(VillagerEntity.class, box, VillagerEntity::isAlive);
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

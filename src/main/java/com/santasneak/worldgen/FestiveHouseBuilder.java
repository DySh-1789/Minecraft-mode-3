package com.santasneak.worldgen;

import com.santasneak.registry.ModBlocks;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import org.jetbrains.annotations.Nullable;

/**
 * Shared builder for modified New Year houses featuring a functional Santa chimney,
 * persistent glowing Christmas tree, milk & cookies, cozy fireplace, bed, door, and homeowner villager.
 */
public final class FestiveHouseBuilder {
    public static final int SIZE_X = 9;
    public static final int SIZE_Z = 9;
    public static final int HEIGHT = 10;

    public static void build(StructureWorldAccess world, BlockPos origin, Random random, boolean spawnEntities) {
        build(world, origin, random, spawnEntities, null);
    }

    public static void build(StructureWorldAccess world, BlockPos origin, Random random,
                             boolean spawnEntities, @Nullable BlockBox chunkBox) {
        // Clear interior & roof headroom, lay cobblestone foundation & floor
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                for (int y = -3; y <= -1; y++) {
                    setBlock(world, origin.add(x, y, z), Blocks.COBBLESTONE.getDefaultState(), chunkBox);
                }
                BlockState floor = (x == 0 || x == SIZE_X - 1 || z == 0 || z == SIZE_Z - 1)
                        ? Blocks.STONE_BRICKS.getDefaultState()
                        : Blocks.SPRUCE_PLANKS.getDefaultState();
                setBlock(world, origin.add(x, 0, z), floor, chunkBox);

                for (int y = 1; y <= HEIGHT; y++) {
                    setBlock(world, origin.add(x, y, z), Blocks.AIR.getDefaultState(), chunkBox);
                }
            }
        }

        // Walls (y = 1..4)
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                boolean onX = (x == 0 || x == SIZE_X - 1);
                boolean onZ = (z == 0 || z == SIZE_Z - 1);
                if (!onX && !onZ) continue;

                boolean corner = onX && onZ;
                for (int y = 1; y <= 4; y++) {
                    BlockState wall = corner ? Blocks.SPRUCE_LOG.getDefaultState() : Blocks.OAK_PLANKS.getDefaultState();
                    if (y == 2 && !corner && (x == 2 || x == 6 || z == 2 || z == 6)) {
                        wall = Blocks.GLASS_PANE.getDefaultState();
                    }
                    if (y == 4 && !corner) {
                        wall = Blocks.STRIPPED_SPRUCE_LOG.getDefaultState();
                    }
                    setBlock(world, origin.add(x, y, z), wall, chunkBox);
                }
            }
        }

        // Front door at (4, 1..2, 0) facing north
        BlockPos doorPos = origin.add(4, 1, 0);
        setBlock(world, doorPos, Blocks.OAK_DOOR.getDefaultState()
                .with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.LOWER), chunkBox);
        setBlock(world, doorPos.up(), Blocks.OAK_DOOR.getDefaultState()
                .with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.UPPER), chunkBox);

        // Porch lanterns flanking the door
        setBlock(world, origin.add(3, 3, -1), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, false), chunkBox);
        setBlock(world, origin.add(5, 3, -1), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, false), chunkBox);
        setBlock(world, origin.add(3, 2, -1), Blocks.SPRUCE_FENCE.getDefaultState(), chunkBox);
        setBlock(world, origin.add(5, 2, -1), Blocks.SPRUCE_FENCE.getDefaultState(), chunkBox);
        setBlock(world, origin.add(3, 1, -1), Blocks.SPRUCE_FENCE.getDefaultState(), chunkBox);
        setBlock(world, origin.add(5, 1, -1), Blocks.SPRUCE_FENCE.getDefaultState(), chunkBox);
        setBlock(world, origin.add(4, 0, -1), Blocks.STONE_BRICKS.getDefaultState(), chunkBox);
        setBlock(world, origin.add(4, 0, -2), Blocks.COBBLESTONE.getDefaultState(), chunkBox);

        // Pitched snowy spruce roof (y = 5..8)
        for (int layer = 0; layer <= 3; layer++) {
            int y = 5 + layer;
            int minX = layer;
            int maxX = SIZE_X - 1 - layer;
            for (int x = minX; x <= maxX; x++) {
                for (int z = 0; z < SIZE_Z; z++) {
                    BlockState roof = (layer == 3)
                            ? Blocks.DARK_OAK_PLANKS.getDefaultState()
                            : Blocks.SPRUCE_PLANKS.getDefaultState();
                    setBlock(world, origin.add(x, y, z), roof, chunkBox);
                    if ((x == minX || x == maxX || layer == 3) && z > 0 && z < SIZE_Z - 1) {
                        setBlock(world, origin.add(x, y + 1, z), Blocks.SNOW.getDefaultState(), chunkBox);
                    }
                }
            }
        }

        // Functional brick fireplace + hollow Chimney stack at (6, 1..9, 6)
        int cx = 6;
        int cz = 6;
        setBlock(world, origin.add(cx, 0, cz), Blocks.BRICKS.getDefaultState(), chunkBox);
        setBlock(world, origin.add(cx, 1, cz + 1), Blocks.BRICKS.getDefaultState(), chunkBox);
        setBlock(world, origin.add(cx + 1, 1, cz + 1), Blocks.BRICKS.getDefaultState(), chunkBox);
        setBlock(world, origin.add(cx + 1, 1, cz), Blocks.CAMPFIRE.getDefaultState(), chunkBox);

        for (int y = 1; y <= 9; y++) {
            setBlock(world, origin.add(cx, y, cz), ModBlocks.CHIMNEY.getDefaultState(), chunkBox);
        }
        setBlock(world, origin.add(cx, 10, cz), Blocks.AIR.getDefaultState(), chunkBox);

        // Glowing Christmas Tree inside at (2, 1..3, 6) — PERSISTENT leaves so it never decays!
        setBlock(world, origin.add(2, 1, 6), ModBlocks.CHRISTMAS_TREE.getDefaultState(), chunkBox);
        setBlock(world, origin.add(2, 2, 6), Blocks.SPRUCE_LEAVES.getDefaultState()
                .with(LeavesBlock.PERSISTENT, true), chunkBox);
        setBlock(world, origin.add(2, 3, 6), Blocks.GOLD_BLOCK.getDefaultState(), chunkBox);

        // Festive red carpet runner leading inside
        for (int z = 1; z <= 5; z++) {
            setBlock(world, origin.add(4, 1, z), Blocks.RED_CARPET.getDefaultState(), chunkBox);
        }

        // Bed for the sleeping homeowner at (1..2, 1, 2)
        BlockPos bedHead = origin.add(1, 1, 2);
        BlockPos bedFoot = origin.add(2, 1, 2);
        setBlock(world, bedHead, Blocks.RED_BED.getDefaultState()
                .with(BedBlock.FACING, Direction.WEST)
                .with(BedBlock.PART, BedPart.HEAD), chunkBox);
        setBlock(world, bedFoot, Blocks.RED_BED.getDefaultState()
                .with(BedBlock.FACING, Direction.WEST)
                .with(BedBlock.PART, BedPart.FOOT), chunkBox);

        // Table with Milk & Cookies at (6, 1..2, 2)
        setBlock(world, origin.add(6, 1, 2), Blocks.SPRUCE_FENCE.getDefaultState(), chunkBox);
        setBlock(world, origin.add(6, 2, 2), ModBlocks.MILK_AND_COOKIES.getDefaultState(), chunkBox);

        // Warm interior hanging lantern
        setBlock(world, origin.add(4, 4, 4), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true), chunkBox);

        // Festive front snow dusting
        setBlock(world, origin.add(1, 1, -1), Blocks.SNOW.getDefaultState(), chunkBox);
        setBlock(world, origin.add(7, 1, -1), Blocks.SNOW.getDefaultState(), chunkBox);

        if (spawnEntities) {
            BlockPos villagerPos = origin.add(2, 1, 3);
            if (chunkBox == null || chunkBox.contains(villagerPos)) {
                VillagerEntity villager = EntityType.VILLAGER.create(world.toServerWorld());
                if (villager != null) {
                    villager.refreshPositionAndAngles(origin.getX() + 2.5, origin.getY() + 1.0, origin.getZ() + 3.5, 0f, 0f);
                    villager.setPersistent();
                    world.spawnEntity(villager);
                }
            }

            // Spawn yard guardian golem safely within piece bounds and only inside matching chunkBox
            BlockPos golemPos = origin.add(4, 1, -2);
            if (random.nextFloat() < 0.45f && (chunkBox == null || chunkBox.contains(golemPos))) {
                IronGolemEntity golem = EntityType.IRON_GOLEM.create(world.toServerWorld());
                if (golem != null) {
                    golem.refreshPositionAndAngles(golemPos.getX() + 0.5, golemPos.getY() + 0.05, golemPos.getZ() + 0.5, 0f, 0f);
                    golem.setPersistent();
                    world.spawnEntity(golem);
                }
            }
        }
    }

    private static void setBlock(StructureWorldAccess world, BlockPos pos, BlockState state, @Nullable BlockBox chunkBox) {
        if (chunkBox == null || chunkBox.contains(pos)) {
            world.setBlockState(pos, state, 2);
        }
    }

    public static BlockPos buildForCommand(ServerWorld world, BlockPos playerPos, Direction facing) {
        // Place house clear of the player and align Y to ground surface
        BlockPos offsetCenter = playerPos.offset(facing, 7);
        int originX = offsetCenter.getX() - SIZE_X / 2;
        int originZ = offsetCenter.getZ() - SIZE_Z / 2;
        int groundY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, offsetCenter.getX(), offsetCenter.getZ()) - 1;
        if (groundY < world.getBottomY() + 2) {
            groundY = playerPos.getY() - 1;
        }
        BlockPos origin = new BlockPos(originX, groundY, originZ);
        build(world, origin, world.getRandom(), true, null);
        return origin;
    }

    private FestiveHouseBuilder() {}
}

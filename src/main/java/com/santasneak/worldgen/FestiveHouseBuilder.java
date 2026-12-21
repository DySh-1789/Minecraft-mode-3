package com.santasneak.worldgen;

import com.santasneak.registry.ModBlocks;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;

/**
 * Shared builder for modified New Year houses featuring a functional Santa chimney,
 * glowing Christmas tree, milk & cookies, cozy fireplace, bed, door, and homeowner villager.
 */
public final class FestiveHouseBuilder {
    public static final int SIZE_X = 9;
    public static final int SIZE_Z = 9;
    public static final int HEIGHT = 10;

    public static void build(StructureWorldAccess world, BlockPos origin, Random random, boolean spawnEntities) {
        // Clear interior & roof headroom slightly
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                // Solid foundation extending down 3 blocks to sit nicely on uneven terrain
                for (int y = -3; y <= -1; y++) {
                    world.setBlockState(origin.add(x, y, z), Blocks.COBBLESTONE.getDefaultState(), 2);
                }
                // Floor
                BlockState floor = (x == 0 || x == SIZE_X - 1 || z == 0 || z == SIZE_Z - 1)
                        ? Blocks.STONE_BRICKS.getDefaultState()
                        : Blocks.SPRUCE_PLANKS.getDefaultState();
                world.setBlockState(origin.add(x, 0, z), floor, 2);

                // Clear air up to roof
                for (int y = 1; y <= HEIGHT; y++) {
                    world.setBlockState(origin.add(x, y, z), Blocks.AIR.getDefaultState(), 2);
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
                    // Festive windows
                    if (y == 2 && !corner && (x == 2 || x == 6 || z == 2 || z == 6)) {
                        wall = Blocks.GLASS_PANE.getDefaultState();
                    }
                    // Accent snowy rim on top wall layer
                    if (y == 4 && !corner) {
                        wall = Blocks.STRIPPED_SPRUCE_LOG.getDefaultState();
                    }
                    world.setBlockState(origin.add(x, y, z), wall, 2);
                }
            }
        }

        // Front door at (4, 1..2, 0) facing north
        BlockPos doorPos = origin.add(4, 1, 0);
        world.setBlockState(doorPos, Blocks.OAK_DOOR.getDefaultState()
                .with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
        world.setBlockState(doorPos.up(), Blocks.OAK_DOOR.getDefaultState()
                .with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);

        // Porch lanterns flanking the door
        world.setBlockState(origin.add(3, 3, -1), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, false), 2);
        world.setBlockState(origin.add(5, 3, -1), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, false), 2);
        world.setBlockState(origin.add(3, 2, -1), Blocks.SPRUCE_FENCE.getDefaultState(), 2);
        world.setBlockState(origin.add(5, 2, -1), Blocks.SPRUCE_FENCE.getDefaultState(), 2);
        world.setBlockState(origin.add(3, 1, -1), Blocks.SPRUCE_FENCE.getDefaultState(), 2);
        world.setBlockState(origin.add(5, 1, -1), Blocks.SPRUCE_FENCE.getDefaultState(), 2);
        world.setBlockState(origin.add(4, 0, -1), Blocks.STONE_BRICKS.getDefaultState(), 2);
        world.setBlockState(origin.add(4, 0, -2), Blocks.COBBLESTONE.getDefaultState(), 2);

        // Pitched snowy spruce roof (y = 5..8)
        for (int layer = 0; layer <= 3; layer++) {
            int y = 5 + layer;
            int minX = layer;
            int maxX = SIZE_X - 1 - layer;
            for (int x = minX; x <= maxX; x++) {
                for (int z = 0; z < SIZE_Z; z++) {
                    BlockState roof = (x == minX || x == maxX)
                            ? Blocks.SPRUCE_PLANKS.getDefaultState()
                            : Blocks.SPRUCE_PLANKS.getDefaultState();
                    world.setBlockState(origin.add(x, y, z), roof, 2);
                    // Snow layer blanket on outer roof slopes
                    if ((x == minX || x == maxX || layer == 3) && z > 0 && z < SIZE_Z - 1) {
                        world.setBlockState(origin.add(x, y + 1, z), Blocks.SNOW.getDefaultState(), 2);
                    }
                }
            }
        }
        // Decorative gables with warm glow
        for (int z : new int[]{0, SIZE_Z - 1}) {
            world.setBlockState(origin.add(4, 6, z), Blocks.LANTERN.getDefaultState(), 2);
        }

        // Functional brick fireplace + hollow Chimney stack at (7, 1..9, 7)
        int cx = 6;
        int cz = 6;
        // Hearth base
        world.setBlockState(origin.add(cx, 0, cz), Blocks.BRICKS.getDefaultState(), 2);
        world.setBlockState(origin.add(cx + 1, 1, cz), Blocks.BRICKS.getDefaultState(), 2);
        world.setBlockState(origin.add(cx, 1, cz + 1), Blocks.BRICKS.getDefaultState(), 2);
        world.setBlockState(origin.add(cx + 1, 1, cz + 1), Blocks.BRICKS.getDefaultState(), 2);
        // Cozy fireplace embers adjacent to chimney bottom
        world.setBlockState(origin.add(cx + 1, 1, cz), Blocks.CAMPFIRE.getDefaultState(), 2);

        // Hollow vertical Chimney blocks straight through roof to sky
        for (int y = 1; y <= 9; y++) {
            world.setBlockState(origin.add(cx, y, cz), ModBlocks.CHIMNEY.getDefaultState(), 2);
        }
        // Red/white festive cap rim around chimney top (leave top air for Santa drop-in!)
        world.setBlockState(origin.add(cx, 10, cz), Blocks.AIR.getDefaultState(), 2);

        // Glowing Christmas Tree inside at (2, 1, 6) — primary gift delivery spot!
        world.setBlockState(origin.add(2, 1, 6), ModBlocks.CHRISTMAS_TREE.getDefaultState(), 2);
        world.setBlockState(origin.add(2, 2, 6), Blocks.SPRUCE_LEAVES.getDefaultState(), 2);
        world.setBlockState(origin.add(2, 3, 6), Blocks.GOLD_BLOCK.getDefaultState(), 2);
        // Festive red carpet runner leading inside
        for (int z = 1; z <= 5; z++) {
            world.setBlockState(origin.add(4, 1, z), Blocks.RED_CARPET.getDefaultState(), 2);
        }

        // Bed for the sleeping homeowner at (1..2, 1, 2)
        BlockPos bedHead = origin.add(1, 1, 2);
        BlockPos bedFoot = origin.add(2, 1, 2);
        world.setBlockState(bedHead, Blocks.RED_BED.getDefaultState()
                .with(BedBlock.FACING, Direction.WEST)
                .with(BedBlock.PART, BedPart.HEAD), 2);
        world.setBlockState(bedFoot, Blocks.RED_BED.getDefaultState()
                .with(BedBlock.FACING, Direction.WEST)
                .with(BedBlock.PART, BedPart.FOOT), 2);

        // Table with Milk & Cookies at (6, 1..2, 2)
        world.setBlockState(origin.add(6, 1, 2), Blocks.SPRUCE_FENCE.getDefaultState(), 2);
        world.setBlockState(origin.add(6, 2, 2), ModBlocks.MILK_AND_COOKIES.getDefaultState(), 2);

        // Warm interior hanging lantern
        world.setBlockState(origin.add(4, 4, 4), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true), 2);

        // Festive front snow dusting
        world.setBlockState(origin.add(1, 1, -1), Blocks.SNOW.getDefaultState(), 2);
        world.setBlockState(origin.add(7, 1, -1), Blocks.SNOW.getDefaultState(), 2);

        if (spawnEntities) {
            VillagerEntity villager = EntityType.VILLAGER.create(world.toServerWorld());
            if (villager != null) {
                villager.refreshPositionAndAngles(origin.getX() + 2.5, origin.getY() + 1.0, origin.getZ() + 3.5, 0f, 0f);
                villager.setPersistent();
                world.spawnEntity(villager);
            }

            // Spawn a yard guardian golem with ~45% chance in worldgen (and always manageable on penalty)
            if (random.nextFloat() < 0.45f) {
                IronGolemEntity golem = EntityType.IRON_GOLEM.create(world.toServerWorld());
                if (golem != null) {
                    golem.refreshPositionAndAngles(origin.getX() + 4.5, origin.getY() + 1.0, origin.getZ() - 3.5, 0f, 0f);
                    golem.setPersistent();
                    world.spawnEntity(golem);
                }
            }
        }
    }

    public static BlockPos buildForCommand(ServerWorld world, BlockPos playerPos, Direction facing) {
        BlockPos origin = playerPos.offset(facing, 4).down(0);
        // Align origin nicely on ground
        build(world, origin, world.getRandom(), true);
        return origin;
    }

    private FestiveHouseBuilder() {}
}

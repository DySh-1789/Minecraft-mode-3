package com.santasneak.block;

import com.santasneak.registry.ModItems;
import com.santasneak.registry.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class ChimneyBlock extends Block {
    private static final VoxelShape OUTLINE_SHAPE = Block.createCuboidShape(0, 0, 0, 16, 16, 16);
    // Hollow 4-wall border collision so players stay inside the shaft when descending from the roof
    // and can't accidentally drift sideways through brick walls.
    private static final VoxelShape COLLISION_SHAPE = VoxelShapes.union(
            Block.createCuboidShape(0, 0, 0, 16, 16, 1.5),
            Block.createCuboidShape(0, 0, 14.5, 16, 16, 16),
            Block.createCuboidShape(0, 0, 1.5, 1.5, 16, 14.5),
            Block.createCuboidShape(14.5, 0, 1.5, 16, 16, 14.5)
    );

    public ChimneyBlock(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINE_SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (entity instanceof PlayerEntity player) {
            boolean wearingSanta = ModItems.countSantaArmorPieces(player) >= 2;
            double climbSpeed = wearingSanta ? 0.28 : 0.16;
            Vec3d vel = player.getVelocity();
            if (player.isSneaking()) {
                // Silent slide down the chimney
                player.setVelocity(vel.x * 0.4, -climbSpeed, vel.z * 0.4);
                player.fallDistance = 0.0f;
                if (!world.isClient) {
                    player.velocityModified = true;
                }
            } else if (vel.y > -0.05) {
                // Climb gently back up when jumping / moving inside the chimney
                player.setVelocity(vel.x * 0.5, climbSpeed, vel.z * 0.5);
                player.fallDistance = 0.0f;
                if (!world.isClient) {
                    player.velocityModified = true;
                }
            }
        }
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.isSneaking() && ModItems.countSantaArmorPieces(player) < 2) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }

        boolean goingDown = player.getY() >= pos.getY() + 0.5 && world.getBlockState(pos.down()).isOf(this);
        BlockPos cursor = pos;
        int steps = 0;
        if (goingDown) {
            while (steps < 16 && world.getBlockState(cursor.down()).isOf(this)) {
                cursor = cursor.down();
                steps++;
            }
            if (steps > 0) {
                BlockPos exit = findSafeExitNearby(world, cursor);
                player.requestTeleport(exit.getX() + 0.5, exit.getY() + 0.05, exit.getZ() + 0.5);
                player.fallDistance = 0.0f;
                world.playSound(null, exit, ModSounds.CHIMNEY_WHOOSH, SoundCategory.PLAYERS, 0.5f, 1.05f);
                return ActionResult.CONSUME;
            }
        } else {
            while (steps < 16 && world.getBlockState(cursor.up()).isOf(this)) {
                cursor = cursor.up();
                steps++;
            }
            if (steps > 0) {
                BlockPos roof = cursor.up();
                player.requestTeleport(roof.getX() + 0.5, roof.getY() + 0.05, roof.getZ() + 0.5);
                player.fallDistance = 0.0f;
                world.playSound(null, roof, ModSounds.CHIMNEY_WHOOSH, SoundCategory.PLAYERS, 0.5f, 1.15f);
                return ActionResult.CONSUME;
            }
        }
        return ActionResult.PASS;
    }

    private BlockPos findSafeExitNearby(World world, BlockPos base) {
        BlockPos[] candidates = new BlockPos[]{
                base.north(), base.south(), base.east(), base.west(),
                base.north(2), base.south(2), base.east(2), base.west(2),
                base
        };
        for (BlockPos c : candidates) {
            boolean spaceFree = world.getBlockState(c).getCollisionShape(world, c).isEmpty()
                    && world.getBlockState(c.up()).getCollisionShape(world, c.up()).isEmpty();
            boolean hasFloor = !world.getBlockState(c.down()).getCollisionShape(world, c.down()).isEmpty();
            if (spaceFree && hasFloor) {
                return c;
            }
        }
        return base;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (world.getBlockState(pos.up()).isAir() && random.nextInt(2) == 0) {
            world.addParticle(
                    ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.25,
                    pos.getY() + 1.05,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.25,
                    0.0, 0.06, 0.0
            );
        }
    }
}

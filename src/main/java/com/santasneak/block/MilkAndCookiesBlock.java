package com.santasneak.block;

import com.santasneak.config.ModConfig;
import com.santasneak.stealth.StealthManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class MilkAndCookiesBlock extends Block {
    private static final VoxelShape SHAPE = Block.createCuboidShape(2, 0, 2, 14, 7, 14);

    public MilkAndCookiesBlock(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        player.getHungerManager().add(6, 0.8f);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 15, 0, false, false));
        world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_DRINK, SoundCategory.PLAYERS, 0.8f, 1.1f);
        world.removeBlock(pos, false);

        if (player instanceof ServerPlayerEntity serverPlayer) {
            StealthManager.reduceSuspicionForPlayer(serverPlayer, 0.45f);
            serverPlayer.sendMessage(Text.literal(ModConfig.get().isRussian()
                    ? "§e[Тайный Санта] §fВкусное молоко и печенье! Подозрение снижено."
                    : "§e[Santa Sneak] §fDelicious milk & cookies! Suspicion reduced."), true);
        }
        return ActionResult.CONSUME;
    }
}

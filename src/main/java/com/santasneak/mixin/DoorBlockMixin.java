package com.santasneak.mixin;

import com.santasneak.game.NoiseManager;
import com.santasneak.game.ShiftManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DoorBlock.class)
public class DoorBlockMixin {
    @Inject(method = "onUse", at = @At("RETURN"))
    private void santasneak$emitDoorNoise(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                          Hand hand, BlockHitResult hit, CallbackInfoReturnable<ActionResult> cir) {
        if (!world.isClient && cir.getReturnValue().isAccepted()
                && world instanceof ServerWorld serverWorld
                && player instanceof ServerPlayerEntity serverPlayer
                && ShiftManager.hasActiveShift(serverPlayer)) {
            float strength = player.isSneaking() ? 0.16f : 0.34f;
            NoiseManager.emitNoise(serverWorld, serverPlayer, Vec3d.ofCenter(pos), 11.0, strength, "door");
        }
    }
}

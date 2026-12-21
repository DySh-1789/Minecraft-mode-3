package com.santasneak.mixin;

import com.santasneak.interrogation.InterrogationManager;
import net.minecraft.entity.passive.VillagerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerEntity.class)
public class VillagerEntityMixin {
    @Inject(method = "mobTick", at = @At("HEAD"))
    private void santasneak$holdPositionDuringInterrogation(CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getWorld().isClient && InterrogationManager.isVillagerInterrogating(self.getUuid())) {
            self.getNavigation().stop();
        }
    }
}

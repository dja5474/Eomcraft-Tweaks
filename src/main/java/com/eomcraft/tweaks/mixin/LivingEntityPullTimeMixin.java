package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.BowPullTime;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** ranged_weapon:pull_time for bows that override releaseUsing: rescale the use ticks handed to them on release. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPullTimeMixin {
    @Redirect(method = "releaseUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getUseItemRemainingTicks()I"))
    private int eomcraft_tweaks$pullTime(LivingEntity self) {
        return BowPullTime.scaleRemaining(self, self.getUseItem(), self.getUseItemRemainingTicks());
    }
}

package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.BowPullTime;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Too Many Bows "pull" model predicate follows ranged_weapon:pull_time (also drives Archers' auto-fire hook). */
@Pseudo
@Mixin(targets = "net.bandit.many_bows.client.ClientInit", remap = false)
public abstract class TooManyBowsPullModelMixin {
    @Redirect(method = "lambda$registerBowProperties$1", remap = false, require = 0,
              at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;m_21212_()I", remap = false))
    private static int eomcraft_tweaks$pullTime(LivingEntity entity) {
        return BowPullTime.scaleRemaining(entity, entity.getUseItem(), entity.getUseItemRemainingTicks());
    }
}

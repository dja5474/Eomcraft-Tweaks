package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.ParryConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.gametechbc.traveloptics.entity.mobs.zaevorath_boss.ZaevorathBossEntity"},
   remap = false
)
public abstract class ZaevorathShieldMixin {
   @Inject(
      method = {"getMaxShieldValue"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0,
      remap = false
   )
   private void eomcraft_tweaks$shieldHealth(CallbackInfoReturnable<Float> cir) {
      double health = ParryConfig.ZAEVORATH_SHIELD.get();
      if (health > 0.0D) {
         cir.setReturnValue((float)health);
      }

   }
}

package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.ParryConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(
   targets = {"com.example.chaotic_world_content.roaring.kaizo.KaizoKnightEntity"},
   remap = false
)
public abstract class KaizoKnightDamageCapMixin {
   @ModifyConstant(
      method = {"m_6469_"},
      constant = {@Constant(
   floatValue = 30.0F
)},
      require = 0,
      remap = false
   )
   private float eomcraft_tweaks$noDamageCap(float cap) {
      return ParryConfig.BOSS_NO_DAMAGE_CAP.get() ? 3.4028235E38F : cap;
   }
}

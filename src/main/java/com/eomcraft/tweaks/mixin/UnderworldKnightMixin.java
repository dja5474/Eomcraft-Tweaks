package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.bossrush.BossRush;
import net.unusual.block_factorys_bosses.entity.boss.knight.UnderworldKnightEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({UnderworldKnightEntity.class})
public abstract class UnderworldKnightMixin {
   @Redirect(
      method = {"processHurt"},
      remap = false,
      at = @At(
   value = "INVOKE",
   ordinal = 0,
   remap = true,
   target = "Lnet/unusual/block_factorys_bosses/entity/boss/knight/UnderworldKnightEntity;isInvulnerable()Z"
)
   )
   private boolean eomcraft_tweaks$ignoreImmuneStacks(UnderworldKnightEntity knight) {
      return ParryConfig.KNIGHT_NO_BLOCK.get() && knight.getImmuneStacks() > 0 ? false : knight.isInvulnerable();
   }

   @Inject(
      method = {"shouldCancelDeath"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void eomcraft_tweaks$onePhaseInBossRush(CallbackInfoReturnable<Boolean> cir) {
      UnderworldKnightEntity knight = (UnderworldKnightEntity)(Object)this;
      if (!knight.level().isClientSide && knight.level().dimension() == BossRush.ARENA) {
         if (ParryConfig.KNIGHT_RUSH_ONE_PHASE.get() && knight.getBossPhase() == 0) {
            cir.setReturnValue(false);
         }

      }
   }
}

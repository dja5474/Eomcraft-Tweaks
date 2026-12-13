package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.util.BaseLock;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AttributeInstance.class})
public abstract class AttributeInstanceMixin implements BaseLock {
   @Unique
   private double eomcraft$lockedBase = 0.0D / 0.0D;

   public void eomcraft$lockBase(double value) {
      this.eomcraft$lockedBase = value;
   }

   @Inject(
      method = {"setBaseValue"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void eomcraft$keepLockedBase(double value, CallbackInfo ci) {
      if (!Double.isNaN(this.eomcraft$lockedBase) && value != this.eomcraft$lockedBase) {
         ci.cancel();
      }

   }
}

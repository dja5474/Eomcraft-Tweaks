package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.ProjectileThrough;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({AbstractArrow.class})
public abstract class AbstractArrowHitMixin {
   @Redirect(
      method = {"onHitEntity"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
)
   )
   private boolean eomcraft_tweaks$hurtThrough(Entity target, DamageSource source, float amount) {
      return ProjectileThrough.hurt(target, source, amount, (Projectile)(Object)this);
   }
}

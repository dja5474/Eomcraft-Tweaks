package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.ModAttributes;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * eomcraft_tweaks:draw_movement — removes (part of) the item-use movement slowdown while drawing a bow / charging a
 * crossbow. Vanilla multiplies movement input by 0.2 while using an item; this becomes 0.2 + 0.8 * value.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerDrawMovementMixin {
    private double eomcraft_tweaks$drawMovement() {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (!(self.getUseItem().getItem() instanceof ProjectileWeaponItem)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, ModAttributes.value(self, ModAttributes.DRAW_MOVEMENT)));
    }

    /** The two "input *= 0.2F" lines of the item-use slowdown. */
    @ModifyConstant(method = "aiStep", constant = @Constant(floatValue = 0.2F))
    private float eomcraft_tweaks$useSlowdown(float slowdown) {
        double value = eomcraft_tweaks$drawMovement();
        return value <= 0.0 ? slowdown : (float) (slowdown + (1.0F - slowdown) * value);
    }

    /** Sprint start check ("!isUsingItem()"): allowed while drawing with no slowdown at all. */
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", ordinal = 1))
    private boolean eomcraft_tweaks$sprintWhileDrawing(LocalPlayer self) {
        return self.isUsingItem() && eomcraft_tweaks$drawMovement() < 1.0;
    }
}

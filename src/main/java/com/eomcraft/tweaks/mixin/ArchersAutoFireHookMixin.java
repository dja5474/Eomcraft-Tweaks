package com.eomcraft.tweaks.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Archers' Auto-Fire Hook can be attached (anvil) to every bow / crossbow from any mod, not only crossbows and the
 * archers:auto_fire_hook_attachables tag. Its auto fire itself already works with any bow that has a "pull" model.
 */
@Pseudo
@Mixin(targets = "net.archers.item.misc.AutoFireHook", remap = false)
public abstract class ArchersAutoFireHookMixin {
    @Shadow(remap = false)
    public static boolean isApplied(ItemStack stack) {
        throw new AssertionError();
    }

    @Inject(method = "isApplicable", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void eomcraft_tweaks$anyBow(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && stack != null && !stack.isEmpty() && stack.getItem() instanceof ProjectileWeaponItem && !isApplied(stack)) {
            cir.setReturnValue(true);
        }
    }
}

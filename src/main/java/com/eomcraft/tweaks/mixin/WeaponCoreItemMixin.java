package com.eomcraft.tweaks.mixin;

import com.finderfeed.fdbosses.content.data_components.ItemCoreDataComponent;
import com.finderfeed.fdbosses.content.items.CoreItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FDBosses' Lightning Core can be put on every bow / crossbow (crafting table), not only items with attack damage.
 * Its effect for bows (arrow hits) is in compat.LightningCoreCompat.
 */
@Pseudo
@Mixin(targets = "com.finderfeed.fdbosses.content.items.WeaponCoreItem", remap = false)
public abstract class WeaponCoreItemMixin {
    @Inject(method = "canBeAppliedTo", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void eomcraft_tweaks$bows(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && stack.getItem() instanceof ProjectileWeaponItem
            && ((CoreItem) (Object) this).coreType == ItemCoreDataComponent.CoreType.LIGHTNING) {
            cir.setReturnValue(true);
        }
    }
}

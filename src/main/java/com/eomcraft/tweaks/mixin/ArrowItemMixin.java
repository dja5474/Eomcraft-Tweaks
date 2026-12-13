package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.InfinityArrows;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Free arrows from eomcraft_tweaks:infinity_arrow count as "infinite" (vanilla bows then make the shot non-pickupable). */
@Mixin(ArrowItem.class)
public abstract class ArrowItemMixin {
    // isInfinite is added by Forge (not obfuscated)
    @Inject(method = "isInfinite", at = @At("RETURN"), cancellable = true, remap = false)
    private void eomcraft_tweaks$infinityArrow(ItemStack stack, ItemStack bow, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && InfinityArrows.isFree(stack)) {
            cir.setReturnValue(true);
        }
    }
}

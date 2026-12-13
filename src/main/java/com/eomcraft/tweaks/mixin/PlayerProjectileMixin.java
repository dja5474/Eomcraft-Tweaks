package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.InfinityArrows;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** eomcraft_tweaks:infinity_arrow — hand out a free arrow where every bow / crossbow looks up its ammo. */
@Mixin(Player.class)
public abstract class PlayerProjectileMixin {
    @Inject(method = "getProjectile", at = @At("RETURN"), cancellable = true)
    private void eomcraft_tweaks$infiniteAmmo(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack replacement = InfinityArrows.replaceAmmo((Player) (Object) this, weapon, cir.getReturnValue());
        if (replacement != null) {
            cir.setReturnValue(replacement);
        }
    }
}

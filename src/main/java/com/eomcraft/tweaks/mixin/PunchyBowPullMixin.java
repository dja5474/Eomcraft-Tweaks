package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.BowPullTime;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.client.renderer.item.ItemProperties;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Punchy overrides every bow's "pull" model value with drawTicks / 20. Rescale it to ranged_weapon:pull_time so the
 * bow model and Archers' Auto-Fire Hook (which fires at pull >= 1) follow the real full draw.
 */
// computeBowPull is Punchy's mixin method, merged into ItemProperties: apply after Punchy (priority > 1000).
@Mixin(value = ItemProperties.class, priority = 1500)
public abstract class PunchyBowPullMixin {
    @Inject(method = "computeBowPull", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void eomcraft_tweaks$pullTime(ItemStack stack, ClientLevel level, LivingEntity entity, CallbackInfoReturnable<Float> cir) {
        Float pull = cir.getReturnValue();
        if (pull != null && pull > 0.0F && entity != null) {
            cir.setReturnValue(pull * 20.0F / BowPullTime.pullTicks(entity));
        }
    }
}

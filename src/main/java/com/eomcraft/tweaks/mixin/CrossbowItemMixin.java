package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.InfinityArrows;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crossbows loaded with a free arrow (eomcraft_tweaks:infinity_arrow, see server.InfinityArrows): the loaded arrow keeps
 * the free marker, and shooting it makes the arrow non-pickupable (like Infinity / creative shots).
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {
    @Shadow
    private static void shootProjectile(Level level, LivingEntity shooter, InteractionHand hand, ItemStack crossbow, ItemStack ammo,
                                        float soundPitch, boolean creative, float velocity, float inaccuracy, float angle) {
        throw new AssertionError();
    }

    @Inject(method = "shootProjectile", at = @At("HEAD"), cancellable = true)
    private static void eomcraft_tweaks$infiniteShot(Level level, LivingEntity shooter, InteractionHand hand, ItemStack crossbow, ItemStack ammo,
                                                     float soundPitch, boolean creative, float velocity, float inaccuracy, float angle, CallbackInfo ci) {
        if (!creative && InfinityArrows.isFree(ammo)) {
            // "creative" only makes the shot arrow non-pickupable
            shootProjectile(level, shooter, hand, crossbow, ammo, soundPitch, true, velocity, inaccuracy, angle);
            ci.cancel();
        }
    }
}

package com.eomcraft.tweaks.mixin;

import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns off Apothic Attributes' own crits: its crit roll on every hit (melee, arrows, spells) and its override of the
 * vanilla crit multiplier. Crits come from Brutality's attributes only; attributeslib:crit_chance / crit_damage are
 * mirrored onto them (server.CritAttributes).
 * Also turns off Apothic's own arrow damage / velocity multipliers: attributeslib:arrow_damage / arrow_velocity are
 * mirrored onto ranged_weapon:damage / velocity instead.
 */
@Pseudo
@Mixin(targets = "dev.shadowsoffire.attributeslib.impl.AttributeEvents", remap = false)
public abstract class ApothCritMixin {
    @Inject(method = "apothCriticalStrike", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void eomcraft_tweaks$noApothCrit(LivingHurtEvent event, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "vanillaCritDmg", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void eomcraft_tweaks$noApothVanillaCritDmg(CriticalHitEvent event, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "arrow", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void eomcraft_tweaks$noApothArrow(EntityJoinLevelEvent event, CallbackInfo ci) {
        ci.cancel();
    }
}

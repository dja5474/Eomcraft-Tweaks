package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.BossDebuffs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
public abstract class BossEffectMixin {
    @Redirect(
        method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canBeAffected(Lnet/minecraft/world/effect/MobEffectInstance;)Z")
    )
    private boolean eomcraft$addEffectCheck(LivingEntity self, MobEffectInstance effect) {
        return BossDebuffs.forced(self, effect) || self.canBeAffected(effect);
    }

    @Redirect(
        method = "forceAddEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canBeAffected(Lnet/minecraft/world/effect/MobEffectInstance;)Z")
    )
    private boolean eomcraft$forceAddEffectCheck(LivingEntity self, MobEffectInstance effect) {
        return BossDebuffs.forced(self, effect) || self.canBeAffected(effect);
    }
}

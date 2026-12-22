package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.ApothicCrits;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lodestone 마법 피해(lodestone:magic_damage)를 넣는 동안을 표시한다: Lodestone은 근접 타격의 LivingDamageEvent.Post에서
 * 공격자의 minecraft:magic 피해를 넣는데, 그 피해에는 Apothic 치명타가 굴려지지 않게 한다 ({@link ApothicCrits#skipApothicRoll}).
 * Lodestone이 없으면 적용되지 않는다.
 */
@Pseudo
@Mixin(targets = "team.lodestar.lodestone.handlers.LodestoneAttributeEventHandler", remap = false)
public abstract class LodestoneMagicDamageMixin {
    @Inject(method = "triggerMagicDamage", at = @At("HEAD"), remap = false, require = 0)
    private static void eomcraft_tweaks$begin(LivingDamageEvent.Post event, CallbackInfo ci) {
        ApothicCrits.beginLodestoneMagic();
    }

    @Inject(method = "triggerMagicDamage", at = @At("RETURN"), remap = false, require = 0)
    private static void eomcraft_tweaks$end(LivingDamageEvent.Post event, CallbackInfo ci) {
        ApothicCrits.endLodestoneMagic();
    }
}

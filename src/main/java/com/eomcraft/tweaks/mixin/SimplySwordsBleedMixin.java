package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.ApothicCrits;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Simply Swords 출혈(BleedEffect) 피해를 넣는 동안을 표시한다: 출혈은 효과 틱마다 공격자 명의의 indirect_magic 피해를 넣는데,
 * 그 피해에는 Apothic 치명타가 굴려지지 않게 한다 ({@link ApothicCrits#skipApothicRoll}). Simply Swords가 없으면 적용되지 않는다.
 */
@Pseudo
@Mixin(targets = "net.sweenus.simplyswords.effect.BleedEffect", remap = false)
public abstract class SimplySwordsBleedMixin {
    @Inject(method = "applyEffectTick", at = @At("HEAD"), remap = false, require = 0)
    private void eomcraft_tweaks$begin(LivingEntity entity, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        ApothicCrits.beginNoCrit();
    }

    @Inject(method = "applyEffectTick", at = @At("RETURN"), remap = false, require = 0)
    private void eomcraft_tweaks$end(LivingEntity entity, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        ApothicCrits.endNoCrit();
    }
}

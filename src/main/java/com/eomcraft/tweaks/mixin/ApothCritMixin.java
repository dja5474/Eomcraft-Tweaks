package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.ApothicCrits;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Apothic Attributes 치명타 조정.
 * <p>치명타가 터지면(Apothic이 자기 치명타 파티클을 보내는 순간) 점프 치명타 효과도 낸다: {@link ApothicCrits#playCritEffect}.
 * <p>치명타 굴림을 건너뛸 피해: Iron's Spellbooks 주문(GTBCS 주문 치명타가 Apothic 수치로 이미 굴림)과
 * 마법 근접 추가 피해(근접 타격에서 이미 굴림). 판단은 {@link ApothicCrits#skipApothicRoll}.
 * Apothic Attributes가 없으면 적용되지 않는다.
 */
@Pseudo
@Mixin(targets = "dev.shadowsoffire.apothic_attributes.impl.AttributeEvents", remap = false)
public abstract class ApothCritMixin {
    @Inject(method = "apothCriticalStrike", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void eomcraft_tweaks$skipCrit(LivingIncomingDamageEvent event, CallbackInfo ci) {
        if (ApothicCrits.skipApothicRoll(event.getSource())) {
            ci.cancel();
        }
    }

    @Inject(method = "apothCriticalStrike", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/network/PacketDistributor;sendToPlayersTrackingChunk(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;[Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"),
            remap = false, require = 0)
    private void eomcraft_tweaks$critEffect(LivingIncomingDamageEvent event, CallbackInfo ci) {
        ApothicCrits.playCritEffect(event);
    }
}

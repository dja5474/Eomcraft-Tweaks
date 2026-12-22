package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.ApothicCrits;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Apothic Attributes 치명타 조정.
 * <p>치명타 효과를 점프 치명타 효과로 바꾼다: Apothic 자체 치명타 파티클을 보내지 않고, 굴림이 끝나면
 * {@link ApothicCrits#endApothicRoll}이 바닐라 치명타 효과와 피해 숫자 모드의 치명타 표시를 낸다.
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
            return;
        }
        ApothicCrits.beginApothicRoll(event);
    }

    /** 치명타가 터졌을 때만 오는 곳: Apothic 자체 치명타 파티클 전송. */
    @Redirect(method = "apothCriticalStrike", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/network/PacketDistributor;sendToPlayersTrackingChunk(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;[Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"),
            remap = false, require = 0)
    private void eomcraft_tweaks$replaceCritParticle(ServerLevel level, ChunkPos pos, CustomPacketPayload payload, CustomPacketPayload[] payloads) {
        if (ApothicCrits.onApothicCrit()) {
            PacketDistributor.sendToPlayersTrackingChunk(level, pos, payload, payloads);
        }
    }

    @Inject(method = "apothCriticalStrike", at = @At("RETURN"), remap = false, require = 0)
    private void eomcraft_tweaks$critEffect(LivingIncomingDamageEvent event, CallbackInfo ci) {
        ApothicCrits.endApothicRoll(event);
    }
}

package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.bossrush.BossRush;
import net.minecraft.advancements.Advancement;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    @Inject(method = "award(Lnet/minecraft/advancements/Advancement;Ljava/lang/String;)Z", at = @At("HEAD"), cancellable = true)
    private void eomcraft_tweaks$noArenaAdvancements(Advancement advancement, String criterion, CallbackInfoReturnable<Boolean> cir) {
        if (this.player != null && this.player.level().dimension() == BossRush.ARENA) {
            cir.setReturnValue(false);
        }
    }
}

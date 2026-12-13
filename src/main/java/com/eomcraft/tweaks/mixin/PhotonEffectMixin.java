package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.compat.PhotonFx;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {"com.lowdragmc.photon.client.fx.EntityEffect", "com.lowdragmc.photon.client.fx.BlockEffect"}, remap = false)
public abstract class PhotonEffectMixin {
    @Inject(method = "start()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void eomcraft_tweaks$blockFx(CallbackInfo ci) {
        if (PhotonFx.blocked(this)) {
            ci.cancel();
        }
    }
}

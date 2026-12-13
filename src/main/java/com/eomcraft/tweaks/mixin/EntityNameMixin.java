package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.client.ClientMobLevels;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityNameMixin {
    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void eomcraft_tweaks$prefixLevel(CallbackInfoReturnable<Component> cir) {
        Entity self = (Entity)(Object)this;
        if (self instanceof Mob && self.level() != null && self.level().isClientSide) {
            int level = ClientMobLevels.get(self);
            if (level > 0) {
                cir.setReturnValue(Component.empty().append(ClientMobLevels.label(level)).append(" ").append((Component)cir.getReturnValue()));
            }
        }
    }
}

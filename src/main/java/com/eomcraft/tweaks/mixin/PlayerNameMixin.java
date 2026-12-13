package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.client.ClientMobLevels;
import com.eomcraft.tweaks.client.ClientTitles;
import com.eomcraft.tweaks.title.TitleServer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerNameMixin {
    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void eomcraft_tweaks$prefixLevel(CallbackInfoReturnable<Component> cir) {
        Player self = (Player)(Object)this;
        if (self.level() != null && self.level().isClientSide && self != Minecraft.getInstance().player) {
            int level = ClientMobLevels.get(self);
            Component title = ClientTitles.get(self.getUUID());
            if (level > 0 || title != null) {
                MutableComponent name = Component.empty();
                if (title != null) {
                    name.append(TitleServer.bracketed(title)).append(" ");
                }

                if (level > 0) {
                    name.append(ClientMobLevels.label(level).copy().withStyle(s -> s.withColor(15780231))).append(" ");
                }

                cir.setReturnValue(name.append((Component)cir.getReturnValue()));
            }
        }
    }
}

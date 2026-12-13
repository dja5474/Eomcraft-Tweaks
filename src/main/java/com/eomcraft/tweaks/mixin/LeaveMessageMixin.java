package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.title.TitleServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class LeaveMessageMixin {
    @Redirect(
        method = "onDisconnect",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getDisplayName()Lnet/minecraft/network/chat/Component;")
    )
    private Component eomcraft_tweaks$nameWithoutTitle(ServerPlayer player) {
        return TitleServer.nameWithoutTitle(player);
    }
}

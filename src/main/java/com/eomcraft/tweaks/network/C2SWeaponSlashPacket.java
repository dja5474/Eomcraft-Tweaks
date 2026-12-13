package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.server.WeaponProjectiles;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record C2SWeaponSlashPacket() {
    public static void encode(C2SWeaponSlashPacket msg, FriendlyByteBuf buf) {
    }

    public static C2SWeaponSlashPacket decode(FriendlyByteBuf buf) {
        return new C2SWeaponSlashPacket();
    }

    public static void handle(C2SWeaponSlashPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
                WeaponProjectiles.trySlash(player);
            }
        });
        c.setPacketHandled(true);
    }
}

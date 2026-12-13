package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.party.PartyServer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record C2SPartyActionPacket(C2SPartyActionPacket.Action action, String arg) {
    public static void encode(C2SPartyActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.arg, 64);
    }

    public static C2SPartyActionPacket decode(FriendlyByteBuf buf) {
        return new C2SPartyActionPacket((C2SPartyActionPacket.Action)buf.readEnum(C2SPartyActionPacket.Action.class), buf.readUtf(64));
    }

    public static void handle(C2SPartyActionPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
                PartyServer.handle(player, msg.action, msg.arg);
            }
        });
        c.setPacketHandled(true);
    }

    public enum Action {
        REFRESH,
        CREATE,
        INVITE,
        KICK,
        LEAVE,
        DISBAND,
        JOIN,
        SET_PUBLIC;
    }
}

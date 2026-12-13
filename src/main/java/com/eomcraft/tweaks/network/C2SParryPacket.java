package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.server.ParryLogic;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record C2SParryPacket(S2CParryAnimPacket.Motion motion) {
    public static void encode(C2SParryPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.motion);
    }

    public static C2SParryPacket decode(FriendlyByteBuf buf) {
        return new C2SParryPacket((S2CParryAnimPacket.Motion)buf.readEnum(S2CParryAnimPacket.Motion.class));
    }

    public static void handle(C2SParryPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
                ParryLogic.tryStartParry(player, msg.motion);
            }
        });
        c.setPacketHandled(true);
    }
}

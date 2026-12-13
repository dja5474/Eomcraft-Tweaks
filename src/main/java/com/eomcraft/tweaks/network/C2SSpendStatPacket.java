package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.level.LevelStat;
import com.eomcraft.tweaks.level.PlayerLevels;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record C2SSpendStatPacket(int stat, int count) {
    public static void encode(C2SSpendStatPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.stat);
        buf.writeVarInt(msg.count);
    }

    public static C2SSpendStatPacket decode(FriendlyByteBuf buf) {
        return new C2SSpendStatPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(C2SSpendStatPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            LevelStat stat = LevelStat.byIndex(msg.stat);
            if (player != null && stat != null && msg.count > 0) {
                PlayerLevels.spend(player, stat, msg.count);
            }
        });
        c.setPacketHandled(true);
    }
}

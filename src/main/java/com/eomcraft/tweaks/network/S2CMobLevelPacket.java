package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.ClientMobLevels;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record S2CMobLevelPacket(int entityId, int level) {
    public static void encode(S2CMobLevelPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.level);
    }

    public static S2CMobLevelPacket decode(FriendlyByteBuf buf) {
        return new S2CMobLevelPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CMobLevelPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMobLevels.set(msg.entityId, msg.level)));
        c.setPacketHandled(true);
    }
}

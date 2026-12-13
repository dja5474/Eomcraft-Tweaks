package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record S2CCooldownPacket(int windowRemaining, int windowTicks, int cooldownTotal, int cooldownRemaining, int attemptCooldown) {
    public static void encode(S2CCooldownPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.windowRemaining);
        buf.writeVarInt(msg.windowTicks);
        buf.writeVarInt(msg.cooldownTotal);
        buf.writeVarInt(msg.cooldownRemaining);
        buf.writeVarInt(msg.attemptCooldown);
    }

    public static S2CCooldownPacket decode(FriendlyByteBuf buf) {
        return new S2CCooldownPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CCooldownPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.setState(msg)));
        c.setPacketHandled(true);
    }
}

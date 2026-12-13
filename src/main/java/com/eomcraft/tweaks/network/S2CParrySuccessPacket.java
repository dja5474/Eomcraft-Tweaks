package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record S2CParrySuccessPacket() {
    public static void encode(S2CParrySuccessPacket msg, FriendlyByteBuf buf) {
    }

    public static S2CParrySuccessPacket decode(FriendlyByteBuf buf) {
        return new S2CParrySuccessPacket();
    }

    public static void handle(S2CParrySuccessPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientPacketHandler::parrySuccess));
        c.setPacketHandled(true);
    }
}

package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.BossRushClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public final class BossRushPackets {
    private BossRushPackets() {
    }

    public record Sync(int state, int remainingTicks, int restTicks, int bossIndex, int bossCount) {
        public static void encode(BossRushPackets.Sync p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.state);
            buf.writeVarInt(p.remainingTicks);
            buf.writeVarInt(p.restTicks);
            buf.writeVarInt(p.bossIndex);
            buf.writeVarInt(p.bossCount);
        }

        public static BossRushPackets.Sync decode(FriendlyByteBuf buf) {
            return new BossRushPackets.Sync(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        public static void handle(BossRushPackets.Sync p, Supplier<Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BossRushClient.onSync(p)));
            ctx.get().setPacketHandled(true);
        }
    }
}

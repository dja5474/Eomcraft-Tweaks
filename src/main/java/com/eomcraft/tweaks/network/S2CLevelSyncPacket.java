package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.ClientLevelState;
import com.eomcraft.tweaks.level.LevelStat;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record S2CLevelSyncPacket(
    int level, int xp, int xpToNext, boolean maxLevel, int points, int[] spent, float[] perPoint, boolean[] available, String gateEntity
) {
    public static void encode(S2CLevelSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.level);
        buf.writeVarInt(msg.xp);
        buf.writeVarInt(msg.xpToNext);
        buf.writeBoolean(msg.maxLevel);
        buf.writeVarInt(msg.points);

        for (int i = 0; i < LevelStat.values().length; i++) {
            buf.writeVarInt(msg.spent[i]);
            buf.writeFloat(msg.perPoint[i]);
            buf.writeBoolean(msg.available[i]);
        }

        buf.writeUtf(msg.gateEntity);
    }

    public static S2CLevelSyncPacket decode(FriendlyByteBuf buf) {
        int level = buf.readVarInt();
        int xp = buf.readVarInt();
        int xpToNext = buf.readVarInt();
        boolean maxLevel = buf.readBoolean();
        int points = buf.readVarInt();
        int n = LevelStat.values().length;
        int[] spent = new int[n];
        float[] perPoint = new float[n];
        boolean[] available = new boolean[n];

        for (int i = 0; i < n; i++) {
            spent[i] = buf.readVarInt();
            perPoint[i] = buf.readFloat();
            available[i] = buf.readBoolean();
        }

        return new S2CLevelSyncPacket(level, xp, xpToNext, maxLevel, points, spent, perPoint, available, buf.readUtf());
    }

    public static void handle(S2CLevelSyncPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientLevelState.set(msg)));
        c.setPacketHandled(true);
    }
}

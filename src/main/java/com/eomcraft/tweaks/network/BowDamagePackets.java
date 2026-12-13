package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.server.BowDamageData;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public final class BowDamagePackets {
    private BowDamagePackets() {
    }

    /** Server -> client: the datapack bow damage table (item id / #tag -> damage), so tooltips match the server. */
    public record Sync(Map<String, Double> values) {
        public static void encode(Sync msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.values.size());
            msg.values.forEach((key, value) -> {
                buf.writeUtf(key);
                buf.writeDouble(value);
            });
        }

        public static Sync decode(FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            Map<String, Double> values = new LinkedHashMap<>();
            for (int i = 0; i < size; i++) {
                values.put(buf.readUtf(), buf.readDouble());
            }
            return new Sync(values);
        }

        public static void handle(Sync msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> BowDamageData.set(msg.values));
            c.setPacketHandled(true);
        }
    }
}

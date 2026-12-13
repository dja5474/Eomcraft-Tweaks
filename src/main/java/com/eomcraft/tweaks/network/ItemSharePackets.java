package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.server.ItemSharing;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent.Context;

public final class ItemSharePackets {
    private ItemSharePackets() {
    }

    public record Range(int start, int end) {
        public static void encode(ItemSharePackets.Range p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.start);
            buf.writeVarInt(p.end);
        }

        public static ItemSharePackets.Range decode(FriendlyByteBuf buf) {
            return new ItemSharePackets.Range(buf.readVarInt(), buf.readVarInt());
        }

        public static void handle(ItemSharePackets.Range p, Supplier<Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    ItemSharing.onRange(player, p.start, p.end);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record Share(int containerId, int slot, ItemStack stack) {
        public static void encode(ItemSharePackets.Share p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.containerId);
            buf.writeVarInt(p.slot);
            buf.writeItem(p.stack);
        }

        public static ItemSharePackets.Share decode(FriendlyByteBuf buf) {
            return new ItemSharePackets.Share(buf.readVarInt(), buf.readVarInt(), buf.readItem());
        }

        public static void handle(ItemSharePackets.Share p, Supplier<Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    ItemSharing.onShare(player, p.containerId, p.slot, p.stack);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}

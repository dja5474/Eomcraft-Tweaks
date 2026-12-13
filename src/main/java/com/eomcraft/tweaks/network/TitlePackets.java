package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.ClientTitles;
import com.eomcraft.tweaks.title.TitleServer;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public final class TitlePackets {
    private TitlePackets() {
    }

    public record Action(TitlePackets.Action.Kind kind, long questId) {
        public static void encode(TitlePackets.Action msg, FriendlyByteBuf buf) {
            buf.writeEnum(msg.kind);
            buf.writeLong(msg.questId);
        }

        public static TitlePackets.Action decode(FriendlyByteBuf buf) {
            return new TitlePackets.Action((TitlePackets.Action.Kind)buf.readEnum(TitlePackets.Action.Kind.class), buf.readLong());
        }

        public static void handle(TitlePackets.Action msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer player = c.getSender();
                if (player != null) {
                    TitleServer.handle(player, msg.kind, msg.questId);
                }
            });
            c.setPacketHandled(true);
        }

        public enum Kind {
            REFRESH,
            SELECT,
            CLEAR;
        }
    }

    public record Entry(long questId, Component name) {
    }

    public record Owned(boolean available, List<TitlePackets.Entry> titles, long selected) {
        public static void encode(TitlePackets.Owned msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.available);
            buf.writeVarInt(msg.titles.size());

            for (TitlePackets.Entry e : msg.titles) {
                buf.writeLong(e.questId);
                buf.writeComponent(e.name);
            }

            buf.writeLong(msg.selected);
        }

        public static TitlePackets.Owned decode(FriendlyByteBuf buf) {
            boolean available = buf.readBoolean();
            int count = buf.readVarInt();
            List<TitlePackets.Entry> titles = new ArrayList<>(count);

            for (int i = 0; i < count; i++) {
                titles.add(new TitlePackets.Entry(buf.readLong(), buf.readComponent()));
            }

            return new TitlePackets.Owned(available, titles, buf.readLong());
        }

        public static void handle(TitlePackets.Owned msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTitles.updateList(msg)));
            c.setPacketHandled(true);
        }
    }

    public record PlayerTitle(UUID player, Component title) {
        public static void encode(TitlePackets.PlayerTitle msg, FriendlyByteBuf buf) {
            buf.writeUUID(msg.player);
            buf.writeBoolean(msg.title != null);
            if (msg.title != null) {
                buf.writeComponent(msg.title);
            }
        }

        public static TitlePackets.PlayerTitle decode(FriendlyByteBuf buf) {
            UUID player = buf.readUUID();
            return new TitlePackets.PlayerTitle(player, buf.readBoolean() ? buf.readComponent() : null);
        }

        public static void handle(TitlePackets.PlayerTitle msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTitles.setTitle(msg.player, msg.title)));
            c.setPacketHandled(true);
        }
    }
}

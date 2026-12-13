package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.client.RollClient;
import com.eomcraft.tweaks.server.RollLogic;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public final class RollPackets {
    private RollPackets() {
    }

    public record Cooldown(int remaining, int total) {
        public static void encode(RollPackets.Cooldown msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.remaining);
            buf.writeVarInt(msg.total);
        }

        public static RollPackets.Cooldown decode(FriendlyByteBuf buf) {
            return new RollPackets.Cooldown(buf.readVarInt(), buf.readVarInt());
        }

        public static void handle(RollPackets.Cooldown msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RollClient.setCooldown(msg.remaining, msg.total)));
            c.setPacketHandled(true);
        }
    }

    public enum Direction {
        FORWARD("roll", false),
        BACKWARD("dash_back", false),
        RIGHT("roll", false),
        LEFT("roll", false);

        public final ResourceLocation animation;
        public final boolean mirrored;

        Direction(String animation, boolean mirrored) {
            this.animation = EomcraftTweaks.id(animation);
            this.mirrored = mirrored;
        }
    }

    public record Roll(RollPackets.Direction direction, boolean animate) {
        public static void encode(RollPackets.Roll msg, FriendlyByteBuf buf) {
            buf.writeEnum(msg.direction);
            buf.writeBoolean(msg.animate);
        }

        public static RollPackets.Roll decode(FriendlyByteBuf buf) {
            return new RollPackets.Roll((RollPackets.Direction)buf.readEnum(RollPackets.Direction.class), buf.readBoolean());
        }

        public static void handle(RollPackets.Roll msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer player = c.getSender();
                if (player != null) {
                    RollLogic.tryRoll(player, msg.direction, msg.animate);
                }
            });
            c.setPacketHandled(true);
        }
    }

    public record RollAnim(int entityId, RollPackets.Direction direction) {
        public static void encode(RollPackets.RollAnim msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId);
            buf.writeEnum(msg.direction);
        }

        public static RollPackets.RollAnim decode(FriendlyByteBuf buf) {
            return new RollPackets.RollAnim(buf.readVarInt(), (RollPackets.Direction)buf.readEnum(RollPackets.Direction.class));
        }

        public static void handle(RollPackets.RollAnim msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RollClient.playOn(msg.entityId, msg.direction)));
            c.setPacketHandled(true);
        }
    }
}

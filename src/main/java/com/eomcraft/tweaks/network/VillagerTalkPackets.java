package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.VillagerDialogueScreen;
import com.eomcraft.tweaks.server.VillagerTalk;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public final class VillagerTalkPackets {

    /** 서버 → 클라이언트: 주민 대화창 열기. */
    public record Open(int entityId, Component speaker, Component text, boolean canTrade) {
        public static void encode(Open msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId);
            buf.writeComponent(msg.speaker);
            buf.writeComponent(msg.text);
            buf.writeBoolean(msg.canTrade);
        }

        public static Open decode(FriendlyByteBuf buf) {
            return new Open(buf.readVarInt(), buf.readComponent(), buf.readComponent(), buf.readBoolean());
        }

        public static void handle(Open msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientOpen.open(msg)));
            c.setPacketHandled(true);
        }
    }

    /** 클라이언트 → 서버: 대화창에서 고른 선택지. */
    public record Choice(int entityId, int choice) {
        public static void encode(Choice msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId);
            buf.writeVarInt(msg.choice);
        }

        public static Choice decode(FriendlyByteBuf buf) {
            return new Choice(buf.readVarInt(), buf.readVarInt());
        }

        public static void handle(Choice msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer player = c.getSender();
                if (player != null) {
                    VillagerTalk.handleChoice(player, msg.entityId, msg.choice);
                }
            });
            c.setPacketHandled(true);
        }
    }

    private static final class ClientOpen {
        static void open(Open msg) {
            Minecraft.getInstance().setScreen(new VillagerDialogueScreen(msg));
        }
    }

    private VillagerTalkPackets() {
    }
}

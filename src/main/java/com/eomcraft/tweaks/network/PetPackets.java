package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.pet.ClientPets;
import com.eomcraft.tweaks.pet.PetStorage;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public final class PetPackets {
    private static final UUID NONE = new UUID(0L, 0L);

    public enum Kind {
        REFRESH,
        STORE,
        SUMMON,
        RIDE,
        RECALL,
        RENAME,
        RELEASE;
    }

    /** 클라이언트 → 서버: 소환수 GUI 동작. */
    public record Action(Kind kind, UUID entry, String arg) {
        public static void encode(Action msg, FriendlyByteBuf buf) {
            buf.writeEnum(msg.kind);
            buf.writeUUID(msg.entry == null ? NONE : msg.entry);
            buf.writeUtf(msg.arg, 64);
        }

        public static Action decode(FriendlyByteBuf buf) {
            return new Action(buf.readEnum(Kind.class), buf.readUUID(), buf.readUtf(64));
        }

        public static void handle(Action msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer player = c.getSender();
                if (player != null) {
                    PetStorage.handle(player, msg.kind, msg.entry, msg.arg);
                }
            });
            c.setPacketHandled(true);
        }
    }

    public record Entry(UUID id, String type, String name, boolean rideable, float health, float maxHealth, CompoundTag data) {
    }

    public record Nearby(int entityId, String type, String name) {
    }

    /** 서버 → 클라이언트: 보관함 목록, 소환 중인 항목, 주변에 보관 가능한 펫. */
    public record Sync(List<Entry> entries, UUID summoned, List<Nearby> nearby, int max) {
        public static void encode(Sync msg, FriendlyByteBuf buf) {
            buf.writeCollection(msg.entries, (b, e) -> {
                b.writeUUID(e.id);
                b.writeUtf(e.type);
                b.writeUtf(e.name);
                b.writeBoolean(e.rideable);
                b.writeFloat(e.health);
                b.writeFloat(e.maxHealth);
                b.writeNbt(e.data);
            });
            buf.writeUUID(msg.summoned == null ? NONE : msg.summoned);
            buf.writeCollection(msg.nearby, (b, n) -> {
                b.writeVarInt(n.entityId);
                b.writeUtf(n.type);
                b.writeUtf(n.name);
            });
            buf.writeVarInt(msg.max);
        }

        public static Sync decode(FriendlyByteBuf buf) {
            List<Entry> entries = buf.readList(b -> new Entry(
                b.readUUID(), b.readUtf(), b.readUtf(), b.readBoolean(), b.readFloat(), b.readFloat(), b.readNbt()
            ));
            UUID summoned = buf.readUUID();
            List<Nearby> nearby = buf.readList(b -> new Nearby(b.readVarInt(), b.readUtf(), b.readUtf()));
            return new Sync(entries, NONE.equals(summoned) ? null : summoned, nearby, buf.readVarInt());
        }

        public static void handle(Sync msg, Supplier<Context> ctx) {
            Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPets.update(msg)));
            c.setPacketHandled(true);
        }
    }

    private PetPackets() {
    }
}

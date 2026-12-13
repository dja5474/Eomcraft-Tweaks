package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.client.party.ClientParty;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record S2CPartyStatePacket(boolean available, S2CPartyStatePacket.Party myParty, List<S2CPartyStatePacket.PartyEntry> parties, List<String> invitable) {
    public static S2CPartyStatePacket unavailable() {
        return new S2CPartyStatePacket(false, null, List.of(), List.of());
    }

    public static void encode(S2CPartyStatePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.available);
        buf.writeBoolean(msg.myParty != null);
        if (msg.myParty != null) {
            S2CPartyStatePacket.Party p = msg.myParty;
            buf.writeUUID(p.id);
            buf.writeUtf(p.name);
            buf.writeBoolean(p.isOwner);
            buf.writeBoolean(p.isPublic);
            buf.writeCollection(p.members, (b, m) -> {
                b.writeUUID(m.id);
                b.writeUtf(m.name);
                b.writeBoolean(m.online);
                b.writeBoolean(m.owner);
            });
        }

        buf.writeCollection(msg.parties, (b, e) -> {
            b.writeUUID(e.id);
            b.writeUtf(e.name);
            b.writeUtf(e.ownerName);
            b.writeVarInt(e.memberCount);
            b.writeBoolean(e.isPublic);
            b.writeBoolean(e.invited);
        });
        buf.writeCollection(msg.invitable, FriendlyByteBuf::writeUtf);
    }

    public static S2CPartyStatePacket decode(FriendlyByteBuf buf) {
        boolean available = buf.readBoolean();
        S2CPartyStatePacket.Party party = null;
        if (buf.readBoolean()) {
            party = new S2CPartyStatePacket.Party(
                buf.readUUID(),
                buf.readUtf(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readList(b -> new S2CPartyStatePacket.Member(b.readUUID(), b.readUtf(), b.readBoolean(), b.readBoolean()))
            );
        }

        List<S2CPartyStatePacket.PartyEntry> parties = buf.readList(
            b -> new S2CPartyStatePacket.PartyEntry(b.readUUID(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readBoolean(), b.readBoolean())
        );
        List<String> invitable = buf.readList(FriendlyByteBuf::readUtf);
        return new S2CPartyStatePacket(available, party, parties, invitable);
    }

    public static void handle(S2CPartyStatePacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientParty.update(msg)));
        c.setPacketHandled(true);
    }

    public record Member(UUID id, String name, boolean online, boolean owner) {
    }

    public record Party(UUID id, String name, boolean isOwner, boolean isPublic, List<S2CPartyStatePacket.Member> members) {
    }

    public record PartyEntry(UUID id, String name, String ownerName, int memberCount, boolean isPublic, boolean invited) {
    }
}

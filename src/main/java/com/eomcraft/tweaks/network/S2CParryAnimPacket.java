package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.client.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record S2CParryAnimPacket(int entityId, S2CParryAnimPacket.Motion motion, float speed) {
    public static void encode(S2CParryAnimPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeEnum(msg.motion);
        buf.writeFloat(msg.speed);
    }

    public static S2CParryAnimPacket decode(FriendlyByteBuf buf) {
        return new S2CParryAnimPacket(buf.readVarInt(), (S2CParryAnimPacket.Motion)buf.readEnum(S2CParryAnimPacket.Motion.class), buf.readFloat());
    }

    public static void handle(S2CParryAnimPacket msg, Supplier<Context> ctx) {
        Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.playAnimation(msg.entityId, msg.motion, msg.speed)));
        c.setPacketHandled(true);
    }

    public enum Motion {
        TWO_HANDED_HEAVY_LR("two_handed_heavy_lr"),
        TWO_HANDED_DOWNUP_RL("two_handed_downup_rl");

        public final ResourceLocation animation;

        Motion(String animation) {
            this.animation = EomcraftTweaks.id(animation);
        }

        public S2CParryAnimPacket.Motion next() {
            S2CParryAnimPacket.Motion[] all = values();
            return all[(this.ordinal() + 1) % all.length];
        }
    }
}

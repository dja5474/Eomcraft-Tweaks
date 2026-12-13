package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.mixin.ItemCombinerMenuAccessor;
import com.eomcraft.tweaks.refine.RefineMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraftforge.network.NetworkEvent;

public record C2SAnvilTabPacket(boolean refine) {
   public static void encode(C2SAnvilTabPacket packet, FriendlyByteBuf buf) {
      buf.writeBoolean(packet.refine);
   }

   public static C2SAnvilTabPacket decode(FriendlyByteBuf buf) {
      return new C2SAnvilTabPacket(buf.readBoolean());
   }

   public static void handle(C2SAnvilTabPacket packet, Supplier<NetworkEvent.Context> ctx) {
      ((NetworkEvent.Context)ctx.get()).enqueueWork(() -> {
         ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
         if (player != null) {
            if (packet.refine) {
               AbstractContainerMenu patt1255$temp = player.containerMenu;
               if (patt1255$temp instanceof AnvilMenu) {
                  AnvilMenu anvil = (AnvilMenu)patt1255$temp;
                  ContainerLevelAccess access = ((ItemCombinerMenuAccessor)anvil).eomcraft_tweaks$access();
                  player.openMenu(new SimpleMenuProvider((id, inv, p) -> new RefineMenu(id, inv, access), Component.translatable("container.eomcraft_tweaks.refine")));
                  return;
               }
            }

            if (!packet.refine) {
               AbstractContainerMenu patt1623$temp = player.containerMenu;
               if (patt1623$temp instanceof RefineMenu) {
                  RefineMenu menu = (RefineMenu)patt1623$temp;
                  ContainerLevelAccess access = menu.access();
                  player.openMenu(new SimpleMenuProvider((id, inv, p) -> new AnvilMenu(id, inv, access), Component.translatable("container.repair")));
               }
            }

         }
      });
      ((NetworkEvent.Context)ctx.get()).setPacketHandled(true);
   }
}

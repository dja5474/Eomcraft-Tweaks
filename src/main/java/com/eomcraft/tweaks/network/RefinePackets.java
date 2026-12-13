package com.eomcraft.tweaks.network;

import com.eomcraft.tweaks.refine.RefineGrade;
import com.eomcraft.tweaks.refine.RefineStats;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public final class RefinePackets {
   private RefinePackets() {
   }

   public static record Sync(Map<RefineStats.Kind, Map<RefineGrade, RefineStats.Bonus[][]>> table) {
      public static void encode(RefinePackets.Sync msg, FriendlyByteBuf buf) {
         buf.writeVarInt(msg.table.size());
         msg.table.forEach((kind, grades) -> {
            buf.writeEnum(kind);
            buf.writeVarInt(grades.size());
            grades.forEach((grade, variants) -> {
               buf.writeEnum(grade);
               buf.writeVarInt(variants.length);

               for(RefineStats.Bonus[] variant : variants) {
                  buf.writeVarInt(variant.length);

                  for(RefineStats.Bonus bonus : variant) {
                     buf.writeEnum(bonus.stat());
                     buf.writeDouble(bonus.value());
                     buf.writeBoolean(bonus.flat());
                  }
               }

            });
         });
      }

      public static RefinePackets.Sync decode(FriendlyByteBuf buf) {
         Map<RefineStats.Kind, Map<RefineGrade, RefineStats.Bonus[][]>> table = new EnumMap(RefineStats.Kind.class);
         int kinds = buf.readVarInt();

         for(int k = 0; k < kinds; ++k) {
            RefineStats.Kind kind = (RefineStats.Kind)buf.readEnum(RefineStats.Kind.class);
            Map<RefineGrade, RefineStats.Bonus[][]> grades = new EnumMap(RefineGrade.class);
            int gradeCount = buf.readVarInt();

            for(int g = 0; g < gradeCount; ++g) {
               RefineGrade grade = (RefineGrade)buf.readEnum(RefineGrade.class);
               RefineStats.Bonus[][] variants = new RefineStats.Bonus[buf.readVarInt()][];

               for(int v = 0; v < variants.length; ++v) {
                  RefineStats.Bonus[] variant = new RefineStats.Bonus[buf.readVarInt()];

                  for(int i = 0; i < variant.length; ++i) {
                     variant[i] = new RefineStats.Bonus((RefineStats.Stat)buf.readEnum(RefineStats.Stat.class), buf.readDouble(), buf.readBoolean());
                  }

                  variants[v] = variant;
               }

               grades.put(grade, variants);
            }

            table.put(kind, grades);
         }

         return new RefinePackets.Sync(table);
      }

      public static void handle(RefinePackets.Sync msg, Supplier<NetworkEvent.Context> ctx) {
         NetworkEvent.Context c = (NetworkEvent.Context)ctx.get();
         c.enqueueWork(() -> RefineStats.setData(msg.table));
         c.setPacketHandled(true);
      }
   }
}

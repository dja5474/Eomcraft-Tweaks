package com.eomcraft.tweaks.refine;

import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.RefinePackets;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class RefineStatsData extends SimpleJsonResourceReloadListener {
   private static final Logger LOGGER = LogUtils.getLogger();

   private RefineStatsData() {
      super(new Gson(), "refine_stats");
   }

   @SubscribeEvent
   public static void onAddReloadListeners(AddReloadListenerEvent event) {
      event.addListener(new RefineStatsData());
   }

   protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
      Map<RefineStats.Kind, Map<RefineGrade, RefineStats.Bonus[][]>> table = new EnumMap(RefineStats.Kind.class);
      int count = 0;

      for(Map.Entry<ResourceLocation, JsonElement> file : files.entrySet()) {
         ResourceLocation id = (ResourceLocation)file.getKey();
         RefineStats.Kind kind = kindOf(id.getPath());
         if (kind == null) {
            LOGGER.warn("Refine stats: {} is not melee / ranged / staff, skipped", id);
         } else if (!((JsonElement)file.getValue()).isJsonObject()) {
            LOGGER.warn("Refine stats: {} is not a JSON object, skipped", id);
         } else {
            for(Map.Entry<String, JsonElement> entry : ((JsonElement)file.getValue()).getAsJsonObject().entrySet()) {
               RefineGrade grade = gradeOf((String)entry.getKey());
               if (grade == null) {
                  LOGGER.warn("Refine stats: {} -> unknown grade '{}', skipped", id, entry.getKey());
               } else {
                  RefineStats.Bonus[][] variants = parseVariants(id, grade, (JsonElement)entry.getValue());
                  if (variants != null) {
                     ((Map)table.computeIfAbsent(kind, (k) -> new EnumMap(RefineGrade.class))).put(grade, variants);
                     ++count;
                  }
               }
            }
         }
      }

      RefineStats.setData(table);
      LOGGER.info("Refine stats: {} grade entries loaded", count);
   }

   private static RefineStats.Bonus[][] parseVariants(ResourceLocation file, RefineGrade grade, JsonElement json) {
      if (!json.isJsonArray()) {
         LOGGER.warn("Refine stats: {} -> {} must be a list of variants, skipped", file, grade.id());
         return null;
      } else {
         JsonArray array = json.getAsJsonArray();
         List<RefineStats.Bonus[]> variants = new ArrayList();

         for(JsonElement variant : array) {
            if (!variant.isJsonObject()) {
               LOGGER.warn("Refine stats: {} -> {}: a variant is not an object, skipped", file, grade.id());
            } else {
               List<RefineStats.Bonus> bonuses = new ArrayList();

               for(Map.Entry<String, JsonElement> e : variant.getAsJsonObject().entrySet()) {
                  RefineStats.Stat stat = RefineStats.Stat.byId((String)e.getKey());
                  if (stat == null) {
                     LOGGER.warn("Refine stats: {} -> {}: unknown stat '{}', skipped", new Object[]{file, grade.id(), e.getKey()});
                  } else {
                     try {
                        double value;
                        boolean flat;
                        if (((JsonElement)e.getValue()).isJsonObject()) {
                           JsonObject o = ((JsonElement)e.getValue()).getAsJsonObject();
                           value = o.get("value").getAsDouble();
                           flat = o.has("flat") ? o.get("flat").getAsBoolean() : stat.flatByDefault();
                        } else {
                           value = ((JsonElement)e.getValue()).getAsDouble();
                           flat = stat.flatByDefault();
                        }

                        bonuses.add(new RefineStats.Bonus(stat, flat ? value : value / 100.0D, flat));
                     } catch (RuntimeException var15) {
                        LOGGER.warn("Refine stats: {} -> {}: '{}' is not a number, skipped", new Object[]{file, grade.id(), e.getKey()});
                     }
                  }
               }

               variants.add((RefineStats.Bonus[])bonuses.toArray(new RefineStats.Bonus[0]));
            }
         }

         if (variants.isEmpty()) {
            variants.add(new RefineStats.Bonus[0]);
         }

         return (RefineStats.Bonus[][])variants.toArray(new RefineStats.Bonus[0][]);
      }
   }

   private static RefineStats.Kind kindOf(String path) {
      try {
         return RefineStats.Kind.valueOf(path.toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   private static RefineGrade gradeOf(String id) {
      for(RefineGrade grade : RefineGrade.values()) {
         if (grade.id().equals(id)) {
            return grade;
         }
      }

      return null;
   }

   @SubscribeEvent
   public static void onDatapackSync(OnDatapackSyncEvent event) {
      RefinePackets.Sync msg = new RefinePackets.Sync(RefineStats.data());
      if (event.getPlayer() != null) {
         ParryNetwork.sendTo(event.getPlayer(), msg);
      } else {
         ParryNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), msg);
      }

   }
}

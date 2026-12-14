package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.mixin.LivingEntityAccessor;
import com.eomcraft.tweaks.util.ConfigCache;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class HurtCooldownBypass {
   private static final Map<LivingEntity, HurtCooldownBypass.Saved> SAVED = new WeakHashMap<>();
   /** 피해 종류별 마지막으로 맞은 시각. 간격이 설정된 종류만 기록한다. */
   private static final Map<LivingEntity, Object2LongMap<ResourceLocation>> LAST_HIT = new WeakHashMap<>();
   private static final String MARK = "eomcraft_tweaks_ignore_hurt_cooldown";
   /** 모든 공격마다 확인하므로 설정 목록은 한 번만 해석해 둔다. */
   private static final ConfigCache<List<? extends String>, Object2IntMap<ResourceLocation>> INTERVALS = new ConfigCache<>(() -> ParryConfig.DAMAGE_INTERVALS.get(), HurtCooldownBypass::parseIntervals);
   private static final ConfigCache<List<? extends String>, Set<ResourceLocation>> IGNORED = new ConfigCache<>(() -> ParryConfig.IGNORE_HURT_COOLDOWN.get(), HurtCooldownBypass::parseIds);

   public static void mark(Entity projectile) {
      projectile.getPersistentData().putBoolean(MARK, true);
   }

   private static boolean isMarked(Entity direct) {
      return direct != null && direct.getPersistentData().getBoolean(MARK);
   }

   private static Object2IntMap<ResourceLocation> parseIntervals(List<? extends String> entries) {
      Object2IntOpenHashMap<ResourceLocation> map = new Object2IntOpenHashMap<>();
      for (String entry : entries) {
         int eq = entry.lastIndexOf('=');
         if (eq > 0) {
            ResourceLocation type = ResourceLocation.tryParse(entry.substring(0, eq).trim());
            try {
               int ticks = Math.max(0, Integer.parseInt(entry.substring(eq + 1).trim()));
               if (type != null && ticks > 0 && !map.containsKey(type)) {
                  map.put(type, ticks);
               }
            } catch (NumberFormatException ignored) {
            }
         }
      }
      return map;
   }

   private static Set<ResourceLocation> parseIds(List<? extends String> entries) {
      Set<ResourceLocation> ids = new HashSet<>();
      for (String entry : entries) {
         ResourceLocation id = ResourceLocation.tryParse(entry.trim());
         if (id != null) {
            ids.add(id);
         }
      }
      return Set.copyOf(ids);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onAttack(LivingAttackEvent event) {
      LivingEntity target = event.getEntity();
      if (target.level().isClientSide) {
         return;
      }

      ResourceLocation type = event.getSource().typeHolder().unwrapKey().map(ResourceKey::location).orElse(null);
      if (type != null) {
         int interval = INTERVALS.get().getInt(type);
         if (interval > 0) {
            long now = target.level().getGameTime();
            Object2LongMap<ResourceLocation> last = LAST_HIT.computeIfAbsent(target, t -> new Object2LongOpenHashMap<>());
            if (last.containsKey(type)) {
               long previous = last.getLong(type);
               if (now - previous < interval && now >= previous) {
                  event.setCanceled(true);
                  return;
               }
            }
            last.put(type, now);
         }
      }

      if ((type != null && IGNORED.get().contains(type)) || isMarked(ProjectileThrough.directEntity(event.getSource()))) {
         SAVED.putIfAbsent(target, new HurtCooldownBypass.Saved(target.invulnerableTime, ((LivingEntityAccessor)target).eomcraft_tweaks$getLastHurt()));
         target.invulnerableTime = 0;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onHurt(LivingHurtEvent event) {
      HurtCooldownBypass.Saved saved = (HurtCooldownBypass.Saved)SAVED.remove(event.getEntity());
      if (saved != null) {
         event.getEntity().invulnerableTime = saved.invulnerableTime;
         ((LivingEntityAccessor)event.getEntity()).eomcraft_tweaks$setLastHurt(saved.lastHurt);
      }

   }

   private HurtCooldownBypass() {
   }

   private static record Saved(int invulnerableTime, float lastHurt) {
   }
}

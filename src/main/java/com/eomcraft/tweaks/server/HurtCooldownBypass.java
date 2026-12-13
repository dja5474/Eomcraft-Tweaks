package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.mixin.LivingEntityAccessor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.damagesource.DamageSource;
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
   private static final Map<LivingEntity, HurtCooldownBypass.Saved> SAVED = new WeakHashMap();
   private static final Map<LivingEntity, Map<String, Long>> LAST_HIT = new WeakHashMap();
   private static final String MARK = "eomcraft_tweaks_ignore_hurt_cooldown";

   public static void mark(Entity projectile) {
      projectile.getPersistentData().putBoolean("eomcraft_tweaks_ignore_hurt_cooldown", true);
   }

   private static boolean isMarked(Entity direct) {
      return direct != null && direct.getPersistentData().getBoolean("eomcraft_tweaks_ignore_hurt_cooldown");
   }

   private static String typeId(DamageSource source) {
      return (String)source.typeHolder().unwrapKey().map((key) -> key.location().toString()).orElse("");
   }

   private static int interval(String type) {
      for(String entry : (List<? extends String>)ParryConfig.DAMAGE_INTERVALS.get()) {
         int eq = entry.lastIndexOf(61);
         if (eq > 0 && entry.substring(0, eq).trim().equals(type)) {
            try {
               return Math.max(0, Integer.parseInt(entry.substring(eq + 1).trim()));
            } catch (NumberFormatException var5) {
            }
         }
      }

      return 0;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onAttack(LivingAttackEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide) {
         String type = typeId(event.getSource());
         int interval = interval(type);
         if (interval > 0) {
            long now = target.level().getGameTime();
            Map<String, Long> last = (Map)LAST_HIT.computeIfAbsent(target, (t) -> new HashMap());
            Long previous = (Long)last.get(type);
            if (previous != null && now - previous < (long)interval && now >= previous) {
               event.setCanceled(true);
               return;
            }

            last.put(type, now);
         }

         if (((List)ParryConfig.IGNORE_HURT_COOLDOWN.get()).contains(type) || isMarked(ProjectileThrough.directEntity(event.getSource()))) {
            SAVED.putIfAbsent(target, new HurtCooldownBypass.Saved(target.invulnerableTime, ((LivingEntityAccessor)target).eomcraft_tweaks$getLastHurt()));
            target.invulnerableTime = 0;
         }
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

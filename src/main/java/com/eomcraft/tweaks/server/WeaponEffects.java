package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.compat.LethalityCompat;
import com.eomcraft.tweaks.util.ConfigCache;
import com.eomcraft.tweaks.util.ItemFilter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class WeaponEffects {
   /** 근접 공격마다 확인하므로 설정은 한 번만 해석해 둔다. */
   private static final ConfigCache<List<? extends String>, List<WeaponEffects.Entry>> ENTRIES = new ConfigCache<>(() -> ParryConfig.WEAPON_EFFECTS.get(), entries -> {
      List<WeaponEffects.Entry> parsed = new ArrayList<>();
      for (String entry : entries) {
         WeaponEffects.Entry e = WeaponEffects.Entry.parse(entry);
         if (e != null) {
            parsed.add(e);
         }
      }
      return List.copyOf(parsed);
   });
   private static final ConfigCache<List<? extends String>, Map<ResourceLocation, WeaponEffects.Burst>> BURSTS = new ConfigCache<>(() -> ParryConfig.WEAPON_EFFECT_BURSTS.get(), entries -> {
      Map<ResourceLocation, WeaponEffects.Burst> map = new HashMap<>();
      for (String entry : entries) {
         WeaponEffects.Burst burst = WeaponEffects.Burst.parse(entry);
         if (burst != null) {
            map.putIfAbsent(burst.effect, burst);
         }
      }
      return Map.copyOf(map);
   });
   private static boolean bursting;

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onHurt(LivingHurtEvent event) {
      LivingEntity target = event.getEntity();
      if (!bursting && !target.level().isClientSide && !(event.getAmount() <= 0.0F)) {
         Entity weapon_ = event.getSource().getEntity();
         if (weapon_ instanceof LivingEntity) {
            LivingEntity attacker = (LivingEntity)weapon_;
            if (event.getSource().getDirectEntity() == attacker) {
               ItemStack weapon = attacker.getMainHandItem();
               if (weapon.isEmpty()) {
                  return;
               }

               for(WeaponEffects.Entry parsed : ENTRIES.get()) {
                  if (parsed.filter.matches(weapon.getItem())) {
                     MobEffect effect = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(parsed.effect);
                     if (effect != null && (parsed.chance >= 100 || attacker.getRandom().nextInt(100) < parsed.chance)) {
                        int amplifier = parsed.nextAmplifier(target.getEffect(effect));
                        WeaponEffects.Burst burst = WeaponEffects.Burst.find(parsed.effect);
                        if (burst != null && amplifier >= burst.threshold) {
                           target.removeEffect(effect);
                           scheduleBurst(target, attacker, burst);
                        } else {
                           target.addEffect(new MobEffectInstance(effect, parsed.duration, amplifier), attacker);
                        }
                     }
                  }
               }

               return;
            }
         }

      }
   }

   private static void scheduleBurst(LivingEntity target, LivingEntity attacker, WeaponEffects.Burst burst) {
      Level server_ = target.level();
      if (server_ instanceof ServerLevel level) {
         MinecraftServer server = level.getServer();
         server.tell(new TickTask(server.getTickCount(), () -> {
            if (target.isAlive()) {
               float damage = (burst.ofMaxHealth ? target.getMaxHealth() : target.getHealth()) * burst.percent / 100.0F;
               if (!(damage <= 0.0F)) {
                  LethalityCompat.playHexedBurst(level, target);
                  bursting = true;

                  try {
                     target.invulnerableTime = 0;
                     target.hurt(target.damageSources().indirectMagic(attacker, attacker), damage);
                     target.invulnerableTime = 0;
                  } finally {
                     bursting = false;
                  }

               }
            }
         }));
      }
   }

   public static boolean isValidBurst(Object o) {
      if (o instanceof String s) {
         if (WeaponEffects.Burst.parse(s) != null) {
            return true;
         }
      }

      return false;
   }

   public static boolean isValid(Object o) {
      if (o instanceof String s) {
         if (WeaponEffects.Entry.parse(s) != null) {
            return true;
         }
      }

      return false;
   }

   private WeaponEffects() {
   }

   static record Burst(ResourceLocation effect, int threshold, float percent, boolean ofMaxHealth) {
      static WeaponEffects.Burst find(ResourceLocation effect) {
         return BURSTS.get().get(effect);
      }

      static WeaponEffects.Burst parse(String entry) {
         int eq = entry.indexOf(61);
         if (eq <= 0) {
            return null;
         } else {
            String[] parts = entry.substring(eq + 1).split(",");
            if (parts.length >= 2 && parts.length <= 3) {
               try {
                  ResourceLocation effect = ResourceLocation.tryParse(entry.substring(0, eq).trim());
                  int threshold = Integer.parseInt(parts[0].trim());
                  float percent = Float.parseFloat(parts[1].trim());
                  String basis = parts.length == 3 ? parts[2].trim() : "current";
                  if (effect != null && threshold >= 0 && threshold <= 255 && !(percent < 0.0F) && !(percent > 1000.0F)) {
                     return !basis.equals("current") && !basis.equals("max") ? null : new WeaponEffects.Burst(effect, threshold, percent, basis.equals("max"));
                  } else {
                     return null;
                  }
               } catch (NumberFormatException var7) {
                  return null;
               }
            } else {
               return null;
            }
         }
      }
   }

   static record Entry(String weapon, ResourceLocation effect, int duration, int amplifier, int chance, int step, int max, ItemFilter.Compiled filter) {
      Entry(String weapon, ResourceLocation effect, int duration, int amplifier, int chance, int step, int max) {
         this(weapon, effect, duration, amplifier, chance, step, max, ItemFilter.compile(List.of(weapon)));
      }

      int nextAmplifier(MobEffectInstance current) {
         return this.step > 0 && current != null ? Math.max(this.amplifier, Math.min(this.max, current.getAmplifier() + this.step)) : this.amplifier;
      }

      static WeaponEffects.Entry parse(String entry) {
         int eq = entry.indexOf(61);
         if (eq <= 0) {
            return null;
         } else {
            String[] parts = entry.substring(eq + 1).split(",");
            if (parts.length >= 3 && parts.length != 5 && parts.length <= 6) {
               try {
                  ResourceLocation effect = ResourceLocation.tryParse(parts[0].trim());
                  int duration = Integer.parseInt(parts[1].trim());
                  int amplifier = Integer.parseInt(parts[2].trim());
                  int chance = parts.length >= 4 ? Integer.parseInt(parts[3].trim()) : 100;
                  int step = parts.length == 6 ? Integer.parseInt(parts[4].trim()) : 0;
                  int max = parts.length == 6 ? Integer.parseInt(parts[5].trim()) : amplifier;
                  return effect != null && duration > 0 && amplifier >= 0 && amplifier <= 255 && chance >= 0 && chance <= 100 && step >= 0 && max >= amplifier && max <= 255 ? new WeaponEffects.Entry(entry.substring(0, eq).trim(), effect, duration, amplifier, chance, step, max) : null;
               } catch (NumberFormatException var9) {
                  return null;
               }
            } else {
               return null;
            }
         }
      }
   }
}

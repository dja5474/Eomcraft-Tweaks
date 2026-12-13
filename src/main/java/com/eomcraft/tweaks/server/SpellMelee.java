package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.mixin.LivingEntityAccessor;
import com.eomcraft.tweaks.util.ItemFilter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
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
public final class SpellMelee {
   private static final String IRONS = "irons_spellbooks";
   private static final String SUFFIX = "_spell_power";
   private static final List<SpellMelee.Pending> PENDING = new ArrayList();
   private static List<? extends String> parsedFrom;
   private static Map<ResourceLocation, List<String>> schoolMap = Map.of();

   private static Map<ResourceLocation, List<String>> schoolMap() {
      List<? extends String> entries = (List)ParryConfig.SPELL_MELEE_SCHOOLS.get();
      if (entries != parsedFrom) {
         Map<ResourceLocation, List<String>> map = new HashMap();

         for(String entry : entries) {
            int eq = entry.indexOf(61);
            if (eq > 0) {
               ResourceLocation id = ResourceLocation.tryParse(entry.substring(0, eq).trim());
               if (id != null) {
                  List<String> schools = new ArrayList();

                  for(String school : entry.substring(eq + 1).split("\\|")) {
                     if (!school.isBlank()) {
                        schools.add(school.trim());
                     }
                  }

                  if (!schools.isEmpty()) {
                     map.put(id, schools);
                  }
               }
            }
         }

         schoolMap = map;
         parsedFrom = entries;
      }

      return schoolMap;
   }

   private static Set<String> schools(ItemStack weapon) {
      Set<String> schools = new LinkedHashSet();
      List<String> configured = (List)schoolMap().get(ForgeRegistries.ITEMS.getKey(weapon.getItem()));
      if (configured != null) {
         schools.addAll(configured);
      }

      if (ItemFilter.matchesAny((List)ParryConfig.SPELL_MELEE_ITEMS.get(), weapon.getItem())) {
         for(Attribute attribute : weapon.getAttributeModifiers(EquipmentSlot.MAINHAND).keySet()) {
            ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
            if (id != null && id.getNamespace().equals("irons_spellbooks") && id.getPath().endsWith("_spell_power")) {
               String school = id.getPath().substring(0, id.getPath().length() - "_spell_power".length());
               if (!school.isEmpty()) {
                  schools.add(school);
               }
            }
         }
      }

      return schools;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onHurt(LivingHurtEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide && ParryConfig.SPELL_MELEE.get()) {
         DamageSource source = event.getSource();
         if (source.is(DamageTypes.PLAYER_ATTACK)) {
            Entity weapon_ = source.getEntity();
            if (weapon_ instanceof Player) {
               Player player = (Player)weapon_;
               if (source.getDirectEntity() == player && target != player) {
                  ItemStack weapon = player.getMainHandItem();
                  if (weapon.isEmpty()) {
                     return;
                  }

                  boolean hasSchool = false;
                  double schoolBonus = -1.0D / 0.0D;

                  for(String candidate : schools(weapon)) {
                     double bonus = bonus(player, candidate + "_spell_power");
                     if (!Double.isNaN(bonus)) {
                        hasSchool = true;
                        schoolBonus = Math.max(schoolBonus, bonus);
                     }
                  }

                  if (!hasSchool) {
                     return;
                  }

                  double spellBonus = bonus(player, "spell_power");
                  double total = schoolBonus + (Double.isNaN(spellBonus) ? 0.0D : spellBonus);
                  float amount = (float)((double)event.getAmount() * ParryConfig.SPELL_MELEE_RATIO.get() * total);
                  if (amount > 0.0F) {
                     PENDING.add(new SpellMelee.Pending(target, player, amount));
                  }

                  return;
               }
            }
         }

      }
   }

   private static double bonus(Player player, String path) {
      Attribute attribute = (Attribute)ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("irons_spellbooks", path));
      return attribute != null && player.getAttribute(attribute) != null ? player.getAttributeValue(attribute) - 1.0D : 0.0D / 0.0D;
   }

   @SubscribeEvent
   public static void onServerTick(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END && !PENDING.isEmpty()) {
         List<SpellMelee.Pending> hits = new ArrayList(PENDING);
         PENDING.clear();

         for(SpellMelee.Pending hit : hits) {
            LivingEntity target = hit.target();
            if (target.isAlive() && !hit.player().isRemoved() && target.level() == hit.player().level()) {
               DamageSource magic = target.damageSources().indirectMagic(hit.player(), hit.player());
               int invulnerableTime = target.invulnerableTime;
               LivingEntityAccessor accessor = (LivingEntityAccessor)target;
               float lastHurt = accessor.eomcraft_tweaks$getLastHurt();
               target.invulnerableTime = 0;
               target.hurt(magic, hit.amount());
               if (target.isAlive()) {
                  target.invulnerableTime = invulnerableTime;
                  accessor.eomcraft_tweaks$setLastHurt(lastHurt);
               }
            }
         }

      }
   }

   private SpellMelee() {
   }

   private static record Pending(LivingEntity target, Player player, float amount) {
   }
}

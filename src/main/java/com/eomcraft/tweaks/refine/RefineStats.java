package com.eomcraft.tweaks.refine;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.util.ItemFilter;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class RefineStats {
   public static final String VARIANT_TAG = "eomcraft_refine_variant";
   private static final Map<RefineStats.Kind, Map<RefineGrade, RefineStats.Bonus[][]>> TABLE = new EnumMap(RefineStats.Kind.class);
   private static volatile Map<RefineStats.Kind, Map<RefineGrade, RefineStats.Bonus[][]>> data = Map.of();
   private static final Map<Item, RefineStats.Kind> KINDS;

   public static Map<RefineStats.Kind, Map<RefineGrade, RefineStats.Bonus[][]>> data() {
      return data;
   }

   public static void setData(Map<RefineStats.Kind, Map<RefineGrade, RefineStats.Bonus[][]>> loaded) {
      data = loaded;
   }

   static RefineStats.Bonus[][] table(RefineStats.Kind kind, RefineGrade grade) {
      Map<RefineGrade, RefineStats.Bonus[][]> byGrade = (Map)data.get(kind);
      RefineStats.Bonus[][] variants = byGrade == null ? null : (RefineStats.Bonus[][])byGrade.get(grade);
      if (variants == null || variants.length == 0) {
         variants = (RefineStats.Bonus[][])((Map)TABLE.get(kind)).get(grade);
      }

      return variants;
   }

   private static RefineStats.Bonus b(RefineStats.Stat stat, int percent) {
      return new RefineStats.Bonus(stat, (double)percent / 100.0D, false);
   }

   private static RefineStats.Bonus f(RefineStats.Stat stat, double amount) {
      return new RefineStats.Bonus(stat, amount, true);
   }

   private static RefineStats.Bonus[] v(RefineStats.Bonus... bonuses) {
      return bonuses;
   }

   private static void put(RefineStats.Kind kind, RefineGrade grade, RefineStats.Bonus[]... variants) {
      ((Map)TABLE.computeIfAbsent(kind, (k) -> new EnumMap(RefineGrade.class))).put(grade, variants);
   }

   public static void clearCache() {
      KINDS.clear();
   }

   public static RefineStats.Kind kind(ItemStack stack) {
      return (RefineStats.Kind)KINDS.computeIfAbsent(stack.getItem(), RefineStats::computeKind);
   }

   private static RefineStats.Kind computeKind(Item item) {
      if (meleeOverride(item)) {
         return RefineStats.Kind.MELEE;
      } else if (isStaff(item)) {
         return RefineStats.Kind.STAFF;
      } else {
         return item instanceof ProjectileWeaponItem ? RefineStats.Kind.RANGED : RefineStats.Kind.MELEE;
      }
   }

   private static boolean meleeOverride(Item item) {
      try {
         return ItemFilter.matchesAny((List)ParryConfig.REFINE_MELEE.get(), item);
      } catch (IllegalStateException var2) {
         return ItemFilter.matchesAny((List)ParryConfig.REFINE_MELEE.getDefault(), item);
      }
   }

   private static boolean isStaff(Item item) {
      for(Class<?> c = item.getClass(); c != null && c != Item.class; c = c.getSuperclass()) {
         if (c.getName().equals("io.redspace.ironsspellbooks.item.weapons.StaffItem")) {
            return true;
         }
      }

      Attribute spellPower = (Attribute)RefineStats.Stat.SPELL_POWER.attribute.get();
      if (spellPower != null && (new ItemStack(item)).getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(spellPower)) {
         return true;
      } else {
         ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
         if (id == null) {
            return false;
         } else {
            String path = id.getPath();
            return path.contains("staff") || path.contains("wand") || path.contains("scepter") || path.contains("rod_of");
         }
      }
   }

   public static int variants(ItemStack stack, RefineGrade grade) {
      return table(kind(stack), grade).length;
   }

   public static List<RefineStats.Bonus> bonuses(ItemStack stack) {
      RefineGrade grade = RefineGrade.of(stack);
      if (grade == null) {
         return List.of();
      } else {
         RefineStats.Bonus[][] variants = table(kind(stack), grade);
         int variant = stack.getTag() == null ? 0 : stack.getTag().getInt("eomcraft_refine_variant");
         return List.of(variants[Math.floorMod(variant, variants.length)]);
      }
   }

   public static boolean active() {
      return ParryConfig.REFINE_STATS.get();
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onAttributes(ItemAttributeModifierEvent event) {
      if (event.getSlotType() == EquipmentSlot.MAINHAND) {
         ItemStack stack = event.getItemStack();
         if (stack.getTag() != null && stack.getTag().contains("eomcraft_refine") && active()) {
            for(RefineStats.Bonus bonus : bonuses(stack)) {
               switch (bonus.stat()) {
                  case ATTACK_DAMAGE:
                     addScaled(event, Attributes.ATTACK_DAMAGE, bonus);
                     break;
                  case ATTACK_SPEED:
                     addScaled(event, Attributes.ATTACK_SPEED, bonus);
                  case MANA_COST:
                     break;
                  default:
                     Attribute attribute = (Attribute)bonus.stat().attribute.get();
                     if (attribute != null) {
                        if (bonus.flat()) {
                           event.addModifier(attribute, new AttributeModifier(bonus.stat().uuid, "Refining " + bonus.stat().id(), bonus.value(), Operation.ADDITION));
                        } else if (bonus.stat() == RefineStats.Stat.RANGED_DAMAGE) {
                           addScaled(event, attribute, bonus);
                        } else {
                           event.addModifier(attribute, new AttributeModifier(bonus.stat().uuid, "Refining " + bonus.stat().id(), bonus.value(), Operation.MULTIPLY_BASE));
                        }
                     }
               }
            }

         }
      }
   }

   private static void addScaled(ItemAttributeModifierEvent event, Attribute attribute, RefineStats.Bonus bonus) {
      double additions = attribute.getDefaultValue();

      for(AttributeModifier m : event.getModifiers().get(attribute)) {
         if (m.getOperation() == Operation.ADDITION) {
            additions += m.getAmount();
         }
      }

      event.addModifier(attribute, new AttributeModifier(bonus.stat().uuid, "Refining " + bonus.stat().id(), additions * bonus.value(), Operation.ADDITION));
   }

   public static void registerManaHook() {
      if (ModList.get().isLoaded("irons_spellbooks")) {
         try {
            @SuppressWarnings("unchecked") Class<Event> type = (Class<Event>)Class.forName("io.redspace.ironsspellbooks.api.events.ChangeManaEvent");
            Method oldMana = type.getMethod("getOldMana");
            Method newMana = type.getMethod("getNewMana");
            Method setNewMana = type.getMethod("setNewMana", Float.TYPE);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, type, (event) -> {
               try {
                  if (!active()) {
                     return;
                  }

                  Player player = ((PlayerEvent)event).getEntity();
                  float from = (Float)oldMana.invoke(event);
                  float to = (Float)newMana.invoke(event);
                  if (to >= from) {
                     return;
                  }

                  double cost = manaCost(player);
                  if (cost == 0.0D) {
                     return;
                  }

                  float spent = (float)((double)(from - to) * (1.0D + cost));
                  setNewMana.invoke(event, Math.max(0.0F, from - spent));
               } catch (ReflectiveOperationException var10) {
               }

            });
         } catch (LinkageError | ReflectiveOperationException var4) {
            LogUtils.getLogger().warn("Refining: Iron's Spellbooks mana hook unavailable, mana cost bonuses are off", var4);
         }

      }
   }

   private static double manaCost(Player player) {
      for(InteractionHand hand : InteractionHand.values()) {
         ItemStack stack = player.getItemInHand(hand);
         if (!stack.isEmpty() && RefineGrade.of(stack) != null) {
            double total = 0.0D;

            for(RefineStats.Bonus bonus : bonuses(stack)) {
               if (bonus.stat() == RefineStats.Stat.MANA_COST) {
                  total += bonus.value();
               }
            }

            if (total != 0.0D) {
               return total;
            }
         }
      }

      return 0.0D;
   }

   public static List<Component> describe(ItemStack stack) {
      List<Component> lines = new ArrayList();

      for(RefineStats.Bonus bonus : bonuses(stack)) {
         String amount;
         if (bonus.flat()) {
            amount = (bonus.value() > 0.0D ? "+" : "") + BigDecimal.valueOf(bonus.value()).stripTrailingZeros().toPlainString();
         } else {
            BigDecimal percent = BigDecimal.valueOf(bonus.value() * 100.0D).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
            amount = (percent.signum() > 0 ? "+" : "") + percent.toPlainString() + "%";
         }

         lines.add(Component.literal(" " + amount + " ").append(Component.translatable("refine.eomcraft_tweaks.stat." + bonus.stat().id())).withStyle((s) -> s.withColor(bonus.stat().good(bonus.value()) ? 5635925 : 16733525)));
      }

      return lines;
   }

   private RefineStats() {
   }

   static {
      RefineStats.Stat D = RefineStats.Stat.ATTACK_DAMAGE;
      RefineStats.Stat S = RefineStats.Stat.ATTACK_SPEED;
      put(RefineStats.Kind.MELEE, RefineGrade.COMMON, v(b(D, -10), b(S, -10)));
      put(RefineStats.Kind.MELEE, RefineGrade.UNCOMMON, v(b(D, 5), b(S, -5)), v(b(D, -5), b(S, 5)));
      put(RefineStats.Kind.MELEE, RefineGrade.RARE, v(b(D, 5)), v(b(S, 5)));
      put(RefineStats.Kind.MELEE, RefineGrade.EPIC, v(b(D, 10)), v(b(S, 10)), v(b(D, 5), b(S, 5)));
      put(RefineStats.Kind.MELEE, RefineGrade.LEGENDARY, v(b(D, 15)), v(b(S, 15), b(D, 5)), v(b(D, 10), b(S, 10)));
      put(RefineStats.Kind.MELEE, RefineGrade.MYTHIC, v(b(D, 25)), v(b(S, 25), b(D, 10)), v(b(D, 20), b(S, 20)));
      put(RefineStats.Kind.MELEE, RefineGrade.SHADOW, v(b(D, 40)), v(b(S, 40), b(D, 20)), v(b(D, 30), b(S, 30)));
      RefineStats.Stat R = RefineStats.Stat.RANGED_DAMAGE;
      RefineStats.Stat W = RefineStats.Stat.DRAW_SPEED;
      RefineStats.Stat P = RefineStats.Stat.PROJECTILE_SPEED;
      put(RefineStats.Kind.RANGED, RefineGrade.COMMON, v(b(R, -10), f(W, 0.5D)));
      put(RefineStats.Kind.RANGED, RefineGrade.UNCOMMON, v(b(R, 5), f(W, 0.2D)), v(b(R, -5), f(W, -0.2D)));
      put(RefineStats.Kind.RANGED, RefineGrade.RARE, v(b(R, 5)), v(f(W, -0.2D)));
      put(RefineStats.Kind.RANGED, RefineGrade.EPIC, v(b(R, 10)), v(f(W, -0.3D)), v(b(R, 5), f(W, -0.2D), f(P, 0.25D)));
      put(RefineStats.Kind.RANGED, RefineGrade.LEGENDARY, v(b(R, 25)), v(f(W, -0.4D), b(R, 15)), v(b(R, 15), f(W, -0.2D), f(P, 0.35D)));
      put(RefineStats.Kind.RANGED, RefineGrade.MYTHIC, v(b(R, 35)), v(f(W, -0.4D), b(R, 25)), v(b(R, 25), f(W, -0.3D), f(P, 0.5D)));
      put(RefineStats.Kind.RANGED, RefineGrade.SHADOW, v(b(R, 60)), v(f(W, -0.5D), b(R, 50)), v(b(R, 40), f(W, -0.5D), f(P, 0.75D)));
      RefineStats.Stat SP = RefineStats.Stat.SPELL_POWER;
      RefineStats.Stat CD = RefineStats.Stat.COOLDOWN;
      RefineStats.Stat MC = RefineStats.Stat.MANA_COST;
      put(RefineStats.Kind.STAFF, RefineGrade.COMMON, v(b(SP, -5), b(MC, 5)));
      put(RefineStats.Kind.STAFF, RefineGrade.UNCOMMON, v(b(MC, 5), b(SP, -5)), v(b(MC, -5), b(SP, 5)));
      put(RefineStats.Kind.STAFF, RefineGrade.RARE, v(b(SP, 10)), v(b(CD, 10)));
      put(RefineStats.Kind.STAFF, RefineGrade.EPIC, v(b(SP, 25)), v(b(CD, 15)), v(b(SP, 15), b(MC, -5)), v(b(CD, 10), b(MC, -5)));
      put(RefineStats.Kind.STAFF, RefineGrade.LEGENDARY, v(b(SP, 45)), v(b(CD, 25), b(SP, 25)), v(b(MC, -30)), v(b(SP, 20), b(MC, -15), b(CD, 10)));
      put(RefineStats.Kind.STAFF, RefineGrade.MYTHIC, v(b(SP, 60)), v(b(CD, 30), b(SP, 35)), v(b(MC, -40)), v(b(SP, 40), b(MC, -20), b(CD, 15)));
      put(RefineStats.Kind.STAFF, RefineGrade.SHADOW, v(b(SP, 90)), v(b(CD, 35), b(SP, 55)), v(b(SP, 60), b(MC, -30), b(CD, 25)));
      KINDS = new ConcurrentHashMap();
   }

   public static record Bonus(RefineStats.Stat stat, double value, boolean flat) {
   }

   public static enum Kind {
      MELEE,
      RANGED,
      STAFF;
   }

   public static enum Stat {
      ATTACK_DAMAGE(() -> Attributes.ATTACK_DAMAGE, "d1f4a1e0-5b1e-4c3a-9a51-7c1e0f3a0001"),
      ATTACK_SPEED(() -> Attributes.ATTACK_SPEED, "d1f4a1e0-5b1e-4c3a-9a51-7c1e0f3a0002"),
      RANGED_DAMAGE(attr("ranged_weapon:damage"), "d1f4a1e0-5b1e-4c3a-9a51-7c1e0f3a0003"),
      DRAW_SPEED(attr("ranged_weapon:pull_time"), "d1f4a1e0-5b1e-4c3a-9a51-7c1e0f3a0004"),
      PROJECTILE_SPEED(attr("ranged_weapon:velocity"), "d1f4a1e0-5b1e-4c3a-9a51-7c1e0f3a0005"),
      SPELL_POWER(attr("irons_spellbooks:spell_power"), "d1f4a1e0-5b1e-4c3a-9a51-7c1e0f3a0006"),
      COOLDOWN(attr("irons_spellbooks:cooldown_reduction"), "d1f4a1e0-5b1e-4c3a-9a51-7c1e0f3a0007"),
      MANA_COST(() -> null, "d1f4a1e0-5b1e-4c3a-9a51-7c1e0f3a0008");

      final Supplier<Attribute> attribute;
      final UUID uuid;

      private Stat(Supplier<Attribute> attribute, String uuid) {
         this.attribute = attribute;
         this.uuid = UUID.fromString(uuid);
      }

      public String id() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      public boolean flatByDefault() {
         return this == DRAW_SPEED || this == PROJECTILE_SPEED;
      }

      public static RefineStats.Stat byId(String id) {
         for(RefineStats.Stat stat : values()) {
            if (stat.id().equals(id)) {
               return stat;
            }
         }

         return null;
      }

      boolean good(double value) {
         return this != MANA_COST && this != DRAW_SPEED ? value > 0.0D : value < 0.0D;
      }

      private static Supplier<Attribute> attr(String id) {
         ResourceLocation key = new ResourceLocation(id);
         return () -> (Attribute)ForgeRegistries.ATTRIBUTES.getValue(key);
      }
   }
}

package com.eomcraft.tweaks.level;

import com.eomcraft.tweaks.util.ConfigCache;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

public final class LevelConfig {
   public static final ForgeConfigSpec SPEC;
   public static final ForgeConfigSpec.IntValue MAX_LEVEL;
   public static final ForgeConfigSpec.IntValue XP_BASE;
   public static final ForgeConfigSpec.IntValue XP_PER_LEVEL;
   public static final ForgeConfigSpec.DoubleValue XP_PER_MOB_HEALTH;
   public static final ForgeConfigSpec.DoubleValue XP_BONUS_PER_MOB_LEVEL;
   public static final ForgeConfigSpec.IntValue POINTS_PER_LEVEL;
   public static final ForgeConfigSpec.DoubleValue HEALTH_PER_POINT;
   public static final LevelConfig.StatBonus LEVEL_HEALTH;
   public static final ForgeConfigSpec.IntValue LEVEL_HEALTH_MAX_LEVEL;
   public static final ForgeConfigSpec.DoubleValue DAMAGE_PER_POINT;
   public static final ForgeConfigSpec.DoubleValue ARROW_DAMAGE_PER_POINT;
   public static final ForgeConfigSpec.DoubleValue SPELL_POWER_PER_POINT;
   public static final ForgeConfigSpec.DoubleValue MAX_MANA_PER_POINT;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LEVEL_GATES;
   public static final ForgeConfigSpec.DoubleValue GATE_SHARE_RADIUS;
   public static final ForgeConfigSpec.BooleanValue SCALE_MOBS;
   public static final ForgeConfigSpec.IntValue MOB_LEVEL_VARIANCE;
   public static final LevelConfig.StatBonus MOB_HEALTH;
   public static final LevelConfig.StatBonus MOB_DAMAGE;
   public static final ForgeConfigSpec.DoubleValue MOB_RANGED_DAMAGE_SCALE;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> FIXED_MOB_LEVELS;

   /** 설정 목록은 바뀔 때만 다시 해석한다. (몹이 생길 때마다 불리므로) */
   private static final class Parsed {
      static final ConfigCache<List<? extends String>, Int2ObjectMap<ResourceLocation>> GATES = new ConfigCache<>(() -> LEVEL_GATES.get(), entries -> {
         Int2ObjectOpenHashMap<ResourceLocation> map = new Int2ObjectOpenHashMap<>();
         for (String entry : entries) {
            Map.Entry<Integer, ResourceLocation> gate = parseGate(entry);
            if (gate != null) {
               map.put(gate.getKey().intValue(), gate.getValue());
            }
         }
         return map;
      });
      static final ConfigCache<List<? extends String>, Set<ResourceLocation>> GATE_MOBS = new ConfigCache<>(() -> LEVEL_GATES.get(), entries -> {
         Set<ResourceLocation> mobs = new HashSet<>();
         for (String entry : entries) {
            Map.Entry<Integer, ResourceLocation> gate = parseGate(entry);
            if (gate != null) {
               mobs.add(gate.getValue());
            }
         }
         return Set.copyOf(mobs);
      });
      static final ConfigCache<List<? extends String>, Object2IntMap<ResourceLocation>> FIXED = new ConfigCache<>(() -> FIXED_MOB_LEVELS.get(), entries -> {
         Object2IntOpenHashMap<ResourceLocation> map = new Object2IntOpenHashMap<>();
         map.defaultReturnValue(-1);
         for (String entry : entries) {
            Map.Entry<ResourceLocation, Integer> fixed = parseFixed(entry);
            if (fixed != null) {
               map.put(fixed.getKey(), fixed.getValue().intValue());
            }
         }
         return map;
      });
   }

   public static ResourceLocation gateAt(int level) {
      return Parsed.GATES.get().get(level);
   }

   public static boolean isGateMob(ResourceLocation type) {
      return type != null && Parsed.GATE_MOBS.get().contains(type);
   }

   public static int fixedLevel(ResourceLocation type) {
      return type == null ? -1 : Parsed.FIXED.get().getInt(type);
   }

   static Map.Entry<ResourceLocation, Integer> parseFixed(String entry) {
      int eq = entry.lastIndexOf(61);
      if (eq <= 0) {
         return null;
      } else {
         try {
            ResourceLocation id = ResourceLocation.tryParse(entry.substring(0, eq).trim());
            int level = Integer.parseInt(entry.substring(eq + 1).trim());
            return level >= 1 && id != null ? Map.entry(id, level) : null;
         } catch (NumberFormatException var4) {
            return null;
         }
      }
   }

   static Map.Entry<Integer, ResourceLocation> parseGate(String entry) {
      int eq = entry.indexOf(61);
      if (eq <= 0) {
         return null;
      } else {
         try {
            int level = Integer.parseInt(entry.substring(0, eq).trim());
            ResourceLocation id = ResourceLocation.tryParse(entry.substring(eq + 1).trim());
            return level >= 1 && id != null ? Map.entry(level, id) : null;
         } catch (NumberFormatException var4) {
            return null;
         }
      }
   }

   private LevelConfig() {
   }

   static {
      ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
      b.push("player");
      MAX_LEVEL = b.comment("Highest level for players and mobs.").defineInRange("maxLevel", 120, 1, 10000);
      XP_BASE = b.comment("XP needed to go from level 1 to 2. XP for level L -> L+1 = xpBase + xpPerLevel * (L - 1).").defineInRange("xpBase", 100, 1, 1000000);
      XP_PER_LEVEL = b.comment("Extra XP needed per level (see xpBase).").defineInRange("xpPerLevel", 50, 0, 1000000);
      XP_PER_MOB_HEALTH = b.comment("XP for killing a hostile mob = its base max health * this * (1 + xpBonusPerMobLevel * (mob level - 1)).").defineInRange("xpPerMobHealth", 1.0D, 0.0D, 1000.0D);
      XP_BONUS_PER_MOB_LEVEL = b.comment("Extra XP fraction per mob level above 1 (0.1 = +10% per level).").defineInRange("xpBonusPerMobLevel", 0.1D, 0.0D, 100.0D);
      POINTS_PER_LEVEL = b.comment(new String[]{"Stat points given for each level gained. Players spend them on the stats below in the stat screen", "(click the level badge in the inventory). Total points at level L = L * pointsPerLevel (level 1 already has some)."}).defineInRange("pointsPerLevel", 1, 0, 1000);
      HEALTH_PER_POINT = b.comment("Max health added per stat point (2 = one heart), on top of the level health below.").defineInRange("healthPerPoint", 2.0D, 0.0D, 10000.0D);
      LEVEL_HEALTH = LevelConfig.StatBonus.define(b, "health", "Player max health (automatic, no stat points)", 2, 2.0D);
      LEVEL_HEALTH_MAX_LEVEL = b.comment("Level health stops growing at this level. Defaults: +2 every 2 levels up to 80 -> 20 + 80 = 100 max health at level 80 (plus health stat points).").defineInRange("healthMaxLevel", 80, 0, 10000);
      DAMAGE_PER_POINT = b.comment("Attack damage added per stat point.").defineInRange("attackDamagePerPoint", 1.0D, 0.0D, 10000.0D);
      ARROW_DAMAGE_PER_POINT = b.comment("Bow arrow damage (ranged_weapon:damage, flat) added per stat point (not offered without Ranged Weapon API).").defineInRange("arrowDamagePerPoint", 1.2D, 0.0D, 10000.0D);
      SPELL_POWER_PER_POINT = b.comment("Spell power (irons_spellbooks:spell_power) added per stat point (0.03 = +3%; not offered without Iron's Spells).").defineInRange("spellPowerPerPoint", 0.03D, 0.0D, 10000.0D);
      MAX_MANA_PER_POINT = b.comment("Max mana (irons_spellbooks:max_mana) added per stat point (not offered without Iron's Spells).").defineInRange("maxManaPerPoint", 40.0D, 0.0D, 10000.0D);
      LEVEL_GATES = b.comment(new String[]{"Level-up gates as \"level=entity id\": a player at that level cannot level up until they have killed", "that mob (kills made earlier count too). E.g. \"19=minecraft:warden\" = to go from 19 to 20, kill a Warden."}).defineList("levelGates", List.of("9=minecraft:iron_golem", "19=minecraft:warden", "29=minecraft:ender_dragon"), (o) -> {
         if (o instanceof String s) {
            if (parseGate(s) != null) {
               return true;
            }
         }

         return false;
      });
      GATE_SHARE_RADIUS = b.comment("When a gate mob dies, players within this many blocks of it also get credit (0 = only the killer).").defineInRange("gateShareRadius", 64.0D, 0.0D, 1024.0D);
      b.pop();
      b.push("mobs");
      SCALE_MOBS = b.comment("Give hostile mobs a level when they spawn, following the highest level among online players.").define("scaleMobs", true);
      MOB_LEVEL_VARIANCE = b.comment("Mobs spawn up to this many levels below that highest player level (random, never below 1).").defineInRange("mobLevelVariance", 2, 0, 1000);
      MOB_HEALTH = LevelConfig.StatBonus.define(b, "health", "Mob max health", 2, 3.0D);
      MOB_DAMAGE = LevelConfig.StatBonus.define(b, "attackDamage", "Mob attack damage", 6, 1.0D);
      MOB_RANGED_DAMAGE_SCALE = b.comment(new String[]{"Ranged / indirect hits from a levelled mob (arrows, fireballs, tridents, evoker fangs...) get its", "attack damage level bonus times this added to the damage (1.0 = same as the melee bonus, 0 = off)."}).defineInRange("rangedDamageScale", 1.0D, 0.0D, 100.0D);
      FIXED_MOB_LEVELS = b.comment(new String[]{"Mobs that always spawn at a set level as \"entity id=level\", ignoring player levels and scaleMobs.", "Works for any mob, hostile or not (capped at maxLevel). E.g. [\"minecraft:warden=50\", \"minecraft:zombie=5\"]"}).defineList("fixedLevels", List.of(), (o) -> {
         if (o instanceof String s) {
            if (parseFixed(s) != null) {
               return true;
            }
         }

         return false;
      });
      b.pop();
      SPEC = b.build();
   }

   public static record StatBonus(ForgeConfigSpec.IntValue every, ForgeConfigSpec.DoubleValue amount) {
      static LevelConfig.StatBonus define(ForgeConfigSpec.Builder b, String name, String what, int every, double amount) {
         return new LevelConfig.StatBonus(b.comment(what + " is raised every this many levels (0 = never).").defineInRange(name + "Every", every, 0, 10000), b.comment(what + " added each time.").defineInRange(name + "Amount", amount, 0.0D, 10000.0D));
      }

      public double at(int level) {
         int n = this.every.get();
         return n <= 0 ? 0.0D : (double)(level / n) * this.amount.get();
      }
   }
}

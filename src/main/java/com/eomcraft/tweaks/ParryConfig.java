package com.eomcraft.tweaks;

import com.eomcraft.tweaks.server.WeaponEffects;
import com.eomcraft.tweaks.server.WeaponProjectiles;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

public final class ParryConfig {
   public static final ForgeConfigSpec SPEC;
   public static final ForgeConfigSpec.IntValue PARRY_WINDOW_TICKS;
   public static final ForgeConfigSpec.IntValue CHAIN_PARRY_TICKS;
   public static final ForgeConfigSpec.DoubleValue CHAIN_MOTION_SPEED;
   public static final ForgeConfigSpec.IntValue COOLDOWN_TICKS;
   public static final ForgeConfigSpec.IntValue SUCCESS_COOLDOWN_TICKS;
   public static final ForgeConfigSpec.DoubleValue PARRY_ANGLE;
   public static final ForgeConfigSpec.DoubleValue KNOCKBACK;
   public static final ForgeConfigSpec.IntValue STUN_TICKS;
   public static final ForgeConfigSpec.BooleanValue DEFLECT_PROJECTILES;
   public static final ForgeConfigSpec.BooleanValue PARRY_SOUND;
   public static final ForgeConfigSpec.DoubleValue PARRY_SOUND_VOLUME;
   public static final ForgeConfigSpec.BooleanValue SCREEN_FLASH;
   public static final ForgeConfigSpec.IntValue ROLL_INVULNERABLE_TICKS;
   public static final ForgeConfigSpec.IntValue ROLL_COOLDOWN_TICKS;
   public static final ForgeConfigSpec.IntValue ROLL_DODGE_COOLDOWN_TICKS;
   public static final ForgeConfigSpec.DoubleValue ROLL_DISTANCE;
   public static final ForgeConfigSpec.DoubleValue ROLL_BACK_DISTANCE;
   public static final ForgeConfigSpec.IntValue HUD_OFFSET_X;
   public static final ForgeConfigSpec.IntValue HUD_OFFSET_Y;
   public static final ForgeConfigSpec.IntValue ROLL_HUD_GAP;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> WEAPON_EFFECTS;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> WEAPON_EFFECT_BURSTS;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> IGNORE_HURT_COOLDOWN;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DAMAGE_INTERVALS;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> WEAPON_PROJECTILES;
   public static final ForgeConfigSpec.ConfigValue<String> TITLE_QUEST_TAG;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> TITLE_QUESTS;
   public static final ForgeConfigSpec.BooleanValue TITLE_ALL_QUESTS;
   public static final ForgeConfigSpec.BooleanValue DISABLE_BRUTALITY_FX;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_FX_NAMESPACES;
   public static final ForgeConfigSpec.BooleanValue HIDE_RARITY_LINES;
   public static final ForgeConfigSpec.IntValue REFINE_LOW_HIGHER_CHANCE;
   public static final ForgeConfigSpec.IntValue REFINE_MID_HIGHER_CHANCE;
   public static final ForgeConfigSpec.IntValue REFINE_HIGH_HIGHER_CHANCE;
   public static final ForgeConfigSpec.IntValue REFINE_HIGH_LOWER_CHANCE;
   public static final ForgeConfigSpec.IntValue REFINE_SHADOW_CHANCE;
   public static final ForgeConfigSpec.BooleanValue REFINE_STATS;
   public static final ForgeConfigSpec.BooleanValue NATURAL_GRADES;
   public static final ForgeConfigSpec.IntValue NATURAL_WORN;
   public static final ForgeConfigSpec.IntValue NATURAL_COMMON;
   public static final ForgeConfigSpec.IntValue NATURAL_RARE;
   public static final ForgeConfigSpec.BooleanValue REFINE_GLOW;
   public static final ForgeConfigSpec.DoubleValue REFINE_GLOW_INTENSITY;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> REFINE_INCLUDE;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> REFINE_EXCLUDE;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> REFINE_MELEE;
   public static final ForgeConfigSpec.BooleanValue STRUCTURE_SPACING;
   public static final ForgeConfigSpec.BooleanValue CHAT_ITEM_SHARING;
   public static final ForgeConfigSpec.IntValue BOSS_RUSH_TIME_LIMIT;
   public static final ForgeConfigSpec.IntValue BOSS_RUSH_REST;
   public static final ForgeConfigSpec.BooleanValue BOSS_DEBUFFS;
   public static final ForgeConfigSpec.BooleanValue HIT_INDICATOR_COLORS;
   public static final ForgeConfigSpec.BooleanValue KNIGHT_NO_BLOCK;
   public static final ForgeConfigSpec.BooleanValue KNIGHT_RUSH_ONE_PHASE;
   public static final ForgeConfigSpec.BooleanValue REGISTERED_MAX_HEALTH;
   public static final ForgeConfigSpec.BooleanValue PROJECTILES_ALWAYS_HIT;
   public static final ForgeConfigSpec.BooleanValue BOSS_NO_DAMAGE_CAP;
   public static final ForgeConfigSpec.DoubleValue ZAEVORATH_SHIELD;
   public static final ForgeConfigSpec.BooleanValue SPELL_MELEE;
   public static final ForgeConfigSpec.DoubleValue SPELL_MELEE_RATIO;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SPELL_MELEE_ITEMS;
   public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SPELL_MELEE_SCHOOLS;

   private ParryConfig() {
   }

   static {
      ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
      b.push("parry");
      PARRY_WINDOW_TICKS = b.comment("How long (ticks) the parry window lasts after pressing the key. Attacks from the front are parried, attacks from behind land, other damage is blocked. 20 ticks = 1 second (8 = 0.4s).").defineInRange("parryWindowTicks", 8, 1, 100);
      CHAIN_PARRY_TICKS = b.comment("After each successful parry, attacks from the front are parried for this many more ticks (restarted by every parry, so parries can chain). 20 = 1s.").defineInRange("chainParryTicks", 20, 1, 200);
      CHAIN_MOTION_SPEED = b.comment("Playback speed of the parry motion on chained parries (every parry after the first). 2.0 = twice as fast.").defineInRange("chainMotionSpeed", 2.0D, 0.25D, 5.0D);
      COOLDOWN_TICKS = b.comment("Cooldown (ticks) after the parry window ends without a successful parry.").defineInRange("cooldownTicks", 50, 0, 1200);
      SUCCESS_COOLDOWN_TICKS = b.comment("Cooldown (ticks) after the parry window ends when at least one attack was parried. 4 = 0.2s.").defineInRange("successCooldownTicks", 4, 0, 1200);
      PARRY_ANGLE = b.comment("Attacks within this many degrees of where the player is looking can be parried (total cone angle). 180 = the front half; attacks from behind cannot be parried.").defineInRange("parryAngle", 180.0D, 0.0D, 360.0D);
      KNOCKBACK = b.comment("Knockback strength applied to a melee attacker on a successful parry.").defineInRange("knockback", 0.6D, 0.0D, 5.0D);
      STUN_TICKS = b.comment("Slowness/weakness applied to the attacker on a successful parry (ticks, 0 = none).").defineInRange("stunTicks", 30, 0, 600);
      DEFLECT_PROJECTILES = b.comment("Whether projectiles can be parried (they are knocked back).").define("deflectProjectiles", true);
      b.pop();
      b.push("effects");
      PARRY_SOUND = b.comment("Play the parry sound (random one of parry1~4.ogg) on a successful parry.").define("parrySound", true);
      PARRY_SOUND_VOLUME = b.comment("Volume of the parry sound (1.0 = original file volume).").defineInRange("parrySoundVolume", 0.7D, 0.0D, 2.0D);
      SCREEN_FLASH = b.comment("Flash the screen briefly on a successful parry. Read from each player's own config file.").define("screenFlash", true);
      b.pop();
      b.push("roll");
      ROLL_INVULNERABLE_TICKS = b.comment("How long (ticks) the player cannot be hurt after rolling. 20 = 1 second.").defineInRange("rollInvulnerableTicks", 20, 0, 200);
      ROLL_COOLDOWN_TICKS = b.comment("Cooldown (ticks) between rolls. 100 = 5 seconds.").defineInRange("rollCooldownTicks", 100, 0, 1200);
      ROLL_DODGE_COOLDOWN_TICKS = b.comment("When a roll actually dodges an attack, the cooldown is cut to this many ticks from that moment. 20 = 1 second.").defineInRange("rollDodgeCooldownTicks", 20, 0, 1200);
      ROLL_DISTANCE = b.comment("Roll distance in blocks (forward, sideways, or forward when no direction key is held).").defineInRange("rollDistance", 3.0D, 0.0D, 10.0D);
      ROLL_BACK_DISTANCE = b.comment("Roll distance in blocks when moving backwards.").defineInRange("rollBackDistance", 2.0D, 0.0D, 10.0D);
      HIT_INDICATOR_COLORS = b.comment("Hit Indicator: its red heavy attacks (lunge, slam) cannot be parried, and its blue sure hit cannot be dodged by rolling.").define("hitIndicatorColors", true);
      b.pop();
      b.push("hud");
      HUD_OFFSET_X = b.comment("Moves the parry and roll HUD icons together, in GUI pixels (+ = right). Read from each player's own config file.").defineInRange("hudOffsetX", 0, -2000, 2000);
      HUD_OFFSET_Y = b.comment("Moves the parry and roll HUD icons together, in GUI pixels (+ = down).").defineInRange("hudOffsetY", 0, -2000, 2000);
      ROLL_HUD_GAP = b.comment("Gap between the parry icon and the roll icon, in GUI pixels.").defineInRange("rollHudGap", 4, 0, 100);
      b.pop();
      b.push("weapon_effects");
      WEAPON_EFFECTS = b.comment(new String[]{"Effects put on whatever a weapon hits in melee, as \"weapon=effect,durationTicks,amplifier[,chance%[,stepPerHit,maxAmplifier]]\".", "weapon: \"modid:item\", \"modid:*\" (a whole mod) or \"#modid:tag\". amplifier 0 = level I. chance defaults to 100.", "stepPerHit / maxAmplifier make it stack: every hit while the effect lasts raises the amplifier by stepPerHit, up to maxAmplifier.", "Several entries for the same weapon all apply. Entries whose effect isn't installed are skipped.", "E.g. [\"minecraft:netherite_sword=lethality:hex_flames,100,0\", \"#minecraft:axes=lethality:stained_calamity,200,1,25\", \"minecraft:diamond_sword=lethality:hex_flames,100,4,100,4,24\"]"}).defineList("effects", List.of(), WeaponEffects::isValid);
      WEAPON_EFFECT_BURSTS = b.comment(new String[]{"Bursts for stacking effects above, as \"effect=threshold,percent[,current|max]\": when a hit would raise the effect", "to threshold or more, it is removed instead and the target takes percent % of its current (default) or max health as magic damage.", "E.g. [\"lethality:stained_calamity=50,10\"] works like Lethality's own weapons."}).defineList("bursts", List.of(), WeaponEffects::isValidBurst);
      IGNORE_HURT_COOLDOWN = b.comment(new String[]{"Damage types that ignore the target's post-hit invulnerability (and don't start a new one), so damage-over-time", "effects aren't swallowed by melee hits or vice versa."}).defineList("ignoreHurtCooldown", List.of("lethality:hex_flames"), (o) -> {
         if (o instanceof String s) {
            if (ResourceLocation.tryParse(s) != null) {
               return true;
            }
         }

         return false;
      });
      DAMAGE_INTERVALS = b.comment(new String[]{"Minimum ticks between two hits of a damage type on the same target, as \"damage type=ticks\" (20 = 1 second).", "Needed for damage-over-time listed in ignoreHurtCooldown that would otherwise land every tick."}).defineList("damageIntervals", List.of("lethality:hex_flames=50"), (o) -> {
         if (o instanceof String s) {
            if (s.lastIndexOf(61) > 0 && s.substring(s.lastIndexOf(61) + 1).trim().matches("[0-9]+")) {
               return true;
            }
         }

         return false;
      });
      b.pop();
      b.push("weapon_projectiles");
      WEAPON_PROJECTILES = b.comment(new String[]{"Weapons that fire a Lethality weapon's swing projectiles (needs Lethality), as \"weapon=volley[,damageMultiplier]\".", "volley: gaels_greatsword (3 skulls) or devils_devastation (3 scythes + 2 pitchforks).", "Projectile damage = the weapon's attack damage * damageMultiplier (default 0.5, like Lethality; pitchforks +2).", "weapon: \"modid:item\", \"modid:*\" or \"#modid:tag\". E.g. [\"minecraft:netherite_sword=gaels_greatsword\", \"#minecraft:axes=devils_devastation,0.75\"]"}).defineList("projectiles", List.of(), WeaponProjectiles::isValid);
      b.pop();
      b.push("titles");
      TITLE_QUEST_TAG = b.comment(new String[]{"Completing an FTB Quests quest with this tag (added in the quest editor) earns the quest's name as a title.", "Empty = tags aren't used."}).define("questTag", "title");
      TITLE_QUESTS = b.comment("These quests earn titles too, by quest id (the 16-character id FTB Quests shows, e.g. \"1A2B3C4D5E6F7A8B\").").defineList("quests", List.of(), (o) -> {
         if (o instanceof String s) {
            if (s.matches("[0-9a-fA-F]{1,16}")) {
               return true;
            }
         }

         return false;
      });
      TITLE_ALL_QUESTS = b.comment("Every quest earns its name as a title.").define("allQuests", false);
      b.pop();
      b.push("visual_compat");
      DISABLE_BRUTALITY_FX = b.comment(new String[]{"Turns off Brutality's Photon FX (weapon trails, auras, lightning, gravity fields...).", "With Let There Be Atmosphere these FX turn the held weapon black in first person and the whole screen black in third person.", "Client-side; takes effect for FX started after the change."}).define("disableBrutalityFx", true);
      DISABLED_FX_NAMESPACES = b.comment("Photon FX from these extra mod ids are turned off too (e.g. \"examplemod\"). Brutality is controlled by disableBrutalityFx above.").defineList("disabledFxNamespaces", List.of(), (o) -> o instanceof String);
      HIDE_RARITY_LINES = b.comment("Removes the rarity line (Mythic, Calamitous, Strange...) from Brutality and Lethality item tooltips. Client-side.").define("hideRarityLines", true);
      b.pop();
      b.push("refining");
      REFINE_LOW_HIGHER_CHANCE = b.comment("Chance (%) that the low refining stone gives uncommon (otherwise common).").defineInRange("higherGradeChance", 50, 0, 100);
      REFINE_MID_HIGHER_CHANCE = b.comment("Chance (%) that the mid refining stone gives epic (otherwise rare).").defineInRange("midEpicChance", 30, 0, 100);
      REFINE_HIGH_HIGHER_CHANCE = b.comment("Chance (%) that the high refining stone gives mythic. Whatever highLegendaryChance + highMythicChance leaves below 100 is the chance to fail (stone used up, weapon unchanged).").defineInRange("highMythicChance", 10, 0, 100);
      REFINE_HIGH_LOWER_CHANCE = b.comment("Chance (%) that the high refining stone gives legendary.").defineInRange("highLegendaryChance", 40, 0, 100);
      REFINE_SHADOW_CHANCE = b.comment("Success chance (%) of the shadow refining stone. On failure the stone is used up and the weapon keeps its grade.").defineInRange("shadowSuccessChance", 10, 0, 100);
      REFINE_STATS = b.comment("Refining grades change the weapon's stats: melee attack damage/speed, bow and crossbow ranged damage/draw speed/projectile speed (Apothic Attributes), staff spell power/cooldown reduction/mana cost (Iron's Spellbooks).").define("stats", true);
      NATURAL_GRADES = b.comment("Weapons found in chests or crafted get a random grade: worn / common / rare, weighted by the three values below.").define("naturalGrades", true);
      NATURAL_WORN = b.comment("Weight of the worn grade for found/crafted weapons.").defineInRange("naturalWornWeight", 35, 0, 1000);
      NATURAL_COMMON = b.comment("Weight of the common grade for found/crafted weapons.").defineInRange("naturalCommonWeight", 45, 0, 1000);
      NATURAL_RARE = b.comment("Weight of the rare grade for found/crafted weapons.").defineInRange("naturalRareWeight", 20, 0, 1000);
      REFINE_GLOW = b.comment("Rays of light behind refined weapons in inventory slots, in the colour of their grade. Client-side.").define("glow", true);
      REFINE_GLOW_INTENSITY = b.comment("Brightness of the refining glow at its centre (0.1 - 1.0). Client-side.").defineInRange("glowIntensity", 1.0D, 0.1D, 1.0D);
      REFINE_INCLUDE = b.comment("Extra items that can be refined: \"modid:item\", \"modid:*\" or \"#modid:tag\". Weapons (swords, axes, bows, crossbows, tridents, other mods' weapons with attack damage) and staffs/wands are included already.").defineList("include", List.of(), (o) -> o instanceof String);
      REFINE_EXCLUDE = b.comment("Items that can never be refined (same format).").defineList("exclude", List.of(), (o) -> o instanceof String);
      REFINE_MELEE = b.comment("Weapons that get melee refining stats (attack damage/speed) even though they give spell power or look like staffs (same format).").defineList("meleeOverride", List.of("hazennstuff:fireblossom_rapier", "hazennstuff:draconic_splitter", "hazennstuff:ravens_bane", "hazennstuff:ice_pike", "hazennstuff:o_fortuna", "hazennstuff:ionic_splitter", "hazennstuff:devastator", "hazennstuff:umbranova", "hazennstuff:provocation", "hazennstuff:excalibur", "hazennstuff:the_devourer", "hazennstuff:legionnaire_warlock_axe"), (o) -> o instanceof String);
      b.pop();
      b.push("chat");
      CHAT_ITEM_SHARING = b.comment("Shift + the chat key (T) over an item in any inventory puts the item into the chat; others can hover it to see its tooltip.").define("itemSharing", true);
      b.pop();
      b.push("boss_rush");
      BOSS_RUSH_TIME_LIMIT = b.comment("Boss rush time limit in seconds. The timer only runs while a boss is being fought.").defineInRange("timeLimitSeconds", 900, 30, 36000);
      BOSS_RUSH_REST = b.comment("Rest after each boss, in seconds (the timer is paused; the start key skips it).").defineInRange("restSeconds", 30, 0, 600);
      b.pop();
      b.push("bosses");
      BOSS_DEBUFFS = b.comment("Every boss takes debuffs (harmful effects: poison, slowness, weakness...), even bosses that normally ignore all effects. Bosses = entity type tag \"eomcraft_tweaks:bosses\" (extend it with a datapack).").define("debuffs", true);
      KNIGHT_NO_BLOCK = b.comment("Underworld Knight (Bosses' Rise) never blocks players' hits with its immune stacks (the shield it raises at 75/50/25% health and between phases).").define("underworldKnightNoBlock", true);
      KNIGHT_RUSH_ONE_PHASE = b.comment("In the boss rush arena the Underworld Knight dies when its first phase ends: no fake death cutscene, no second phase.").define("underworldKnightRushOnePhase", true);
      REGISTERED_MAX_HEALTH = b.comment(new String[]{"Mobs whose max health is set by KubeJS / EntityJS (kubejs/startup_scripts, EntityJSEvents.attributes -> e.modify) always get exactly that max health:", "mod configs that change it (Bosses' Rise boss health, health multipliers, Armageddon hardmode...) are ignored. Level bonuses and potions still add on top."}).define("registeredMaxHealth", true);
      PROJECTILES_ALWAYS_HIT = b.comment(new String[]{"Players' arrows, bolts and tridents always hurt monsters and bosses: mobs that dodge, deflect or ignore projectile damage (Endermen, some bosses) take the hit anyway.", "A refused hit is dealt again as eomcraft_tweaks:piercing_shot (same damage, armor still applies). Pets, villagers and other non-hostile mobs are left alone."}).define("projectilesAlwaysHit", true);
      BOSS_NO_DAMAGE_CAP = b.comment("Removes the hardcoded per-hit damage caps of the Roaring Knight (roaring: every hit cut to 30) and the Kaizo Knight (bielgg_spells: hits above 30 cut to 15-30). Armor still applies. Restart to apply.").define("noKnightDamageCap", true);
      ZAEVORATH_SHIELD = b.comment("Zaevorath's (Travel Optics) elemental shield health. By default the shield is as big as its max health. 0 = Travel Optics' own value.").defineInRange("zaevorathShieldHealth", 5000.0D, 0.0D, 1.0E9D);
      b.pop();
      b.push("spell_melee");
      SPELL_MELEE = b.comment(new String[]{"Melee hits with a weapon of an Iron's Spellbooks school (Simply Swords uniques, see 'schools') deal extra magic damage (minecraft:indirect_magic, purple in Damage Numbers):", "melee damage x ratio x (spell power bonus + that school's spell power bonus); bonus = irons_spellbooks:spell_power / <school>_spell_power - 100%.", "Example: spell power +300%, fire spell power +50%, a 10 damage brimstone_claymore hit -> 10 melee + 10 x 0.5 x 3.5 = 17.5 magic damage."}).define("enabled", true);
      SPELL_MELEE_RATIO = b.comment("Share of the melee damage the magic damage is based on (0.5 = half).").defineInRange("ratio", 0.5D, 0.0D, 100.0D);
      SPELL_MELEE_SCHOOLS = b.comment(new String[]{"Weapon schools: \"modid:item=school\" (Iron's school ids: fire, ice, lightning, holy, ender, blood, evocation, nature, eldritch).", "Several schools: \"modid:item=fire|holy\" - the one with the player's highest school bonus counts. Defaults follow Simply Swords' own spell scaling schools."}).defineList("schools", List.of("simplyswords:brimstone_claymore=fire", "simplyswords:watcher_claymore=blood", "simplyswords:the_devourer=eldritch", "simplyswords:storms_edge=lightning", "simplyswords:stormscale=lightning", "simplyswords:awakened_stormscale=lightning", "simplyswords:ionbound_stormscale=lightning", "simplyswords:stormbringer=lightning", "simplyswords:bramblethorn=nature", "simplyswords:watching_warglaive=blood", "simplyswords:toxic_longsword=nature", "simplyswords:emberblade=fire", "simplyswords:hearthflame=fire", "simplyswords:soulkeeper=blood", "simplyswords:twisted_blade=blood", "simplyswords:soulstealer=blood", "simplyswords:soulrender=blood", "simplyswords:soulstalker=eldritch", "simplyswords:soulpyre=blood", "simplyswords:frostfall=ice", "simplyswords:molten_edge=fire", "simplyswords:livyatan=ice|lightning", "simplyswords:icewhisper=ice", "simplyswords:arcanethyst=eldritch", "simplyswords:thunderbrand=lightning", "simplyswords:mjolnir=lightning", "simplyswords:slumbering_lichblade=blood", "simplyswords:waking_lichblade=blood", "simplyswords:awakened_lichblade=blood", "simplyswords:shadowsting=ender", "simplyswords:righteous_relic=fire|holy", "simplyswords:sunfire=fire|holy", "simplyswords:tainted_relic=eldritch", "simplyswords:harbinger=eldritch", "simplyswords:whisperwind=evocation", "simplyswords:dreadwhisper=eldritch", "simplyswords:emberlash=fire", "simplyswords:waxweaver=fire", "simplyswords:hiveheart=nature", "simplyswords:stars_edge=ender", "simplyswords:wickpiercer=fire", "simplyswords:gloampiercer=eldritch", "simplyswords:tempest=fire|ice", "simplyswords:flamewind=fire", "simplyswords:magiscythe=ender", "simplyswords:enigma=evocation", "simplyswords:magispear=evocation", "simplyswords:magiblade=eldritch", "simplyswords:caelestis=eldritch", "simplyswords:dawnquiver=holy", "simplyswords:riftmane=evocation", "simplyswords:wraithfang=ender", "simplyswords:wraithmaw=ender", "simplyswords:bloodwake=blood", "simplyswords:chompolotl=nature", "simplyswords:dreadtide=eldritch"), (o) -> o instanceof String);
      SPELL_MELEE_ITEMS = b.comment("Other weapons that qualify when they themselves carry an irons_spellbooks:<school>_spell_power modifier: \"modid:item\", \"modid:*\" or \"#modid:tag\".").defineList("weapons", List.of("simplyswords:*"), (o) -> o instanceof String);
      b.pop();
      b.push("worldgen");
      STRUCTURE_SPACING = b.comment("Keep big structures from different mods from generating on top of each other (built-in datapack \"eomcraft_tweaks:structure_spacing\"; needs Lithostitched). Applies from the next world load, to newly generated chunks only.").define("structureSpacing", true);
      b.pop();
      SPEC = b.build();
   }
}

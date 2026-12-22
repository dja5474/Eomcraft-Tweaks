package com.eomcraft.tweaks;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * config/eomcraft_tweaks-common.toml. 1.20.1 판과 같은 파일·섹션 이름을 써서 기존 설정을 그대로 옮길 수 있다.
 */
public final class ParryConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue SPELL_MELEE;
    public static final ModConfigSpec.DoubleValue SPELL_MELEE_RATIO;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> SPELL_MELEE_SCHOOLS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> SPELL_MELEE_ITEMS;
    public static final ModConfigSpec.BooleanValue SPELL_MELEE_LODESTONE;

    public static final ModConfigSpec.BooleanValue DISABLE_JUMP_CRIT;
    public static final ModConfigSpec.BooleanValue SPELL_CRIT_FROM_APOTHIC;
    public static final ModConfigSpec.BooleanValue APOTHIC_CRIT_EFFECT;
    public static final ModConfigSpec.BooleanValue LODESTONE_MAGIC_CRIT;
    public static final ModConfigSpec.BooleanValue BLEED_CAN_CRIT;
    public static final ModConfigSpec.BooleanValue SPELL_CRIT_EFFECT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("spell_melee");
        SPELL_MELEE = b.comment(
                "Melee hits with a weapon of an Iron's Spellbooks school (Simply Swords uniques, see 'schools') deal extra magic damage:",
                "melee damage dealt x ratio x spell power; spell power = irons_spellbooks:spell_power x <school>_spell_power (1.0 = 100%, as Iron's spells use).",
                "Only while the player has spell power or that school's spell power above 100% (e.g. brimstone_claymore: spell power or fire spell power).",
                "Example: spell power 150%, fire spell power 120%, a brimstone_claymore hit dealing 10 -> 10 x 0.5 x 1.8 = 9 magic damage.")
                .define("enabled", true);
        SPELL_MELEE_RATIO = b.comment("Share of the melee damage dealt the magic damage is based on (0.5 = half).")
                .defineInRange("ratio", 0.5D, 0.0D, 100.0D);
        SPELL_MELEE_SCHOOLS = b.comment(
                "Weapon schools: \"modid:item=school\" (Iron's school ids: fire, ice, lightning, holy, ender, blood, evocation, nature, eldritch).",
                "Several schools: \"modid:item=fire|holy\" - the one with the player's highest school bonus counts. Defaults follow Simply Swords' own spell scaling schools.")
                .defineListAllowEmpty("schools", List.of(
                    "simplyswords:brimstone_claymore=fire",
                    "simplyswords:watcher_claymore=blood",
                    "simplyswords:the_devourer=eldritch",
                    "simplyswords:storms_edge=lightning",
                    "simplyswords:stormscale=lightning",
                    "simplyswords:awakened_stormscale=lightning",
                    "simplyswords:ionbound_stormscale=lightning",
                    "simplyswords:stormbringer=lightning",
                    "simplyswords:bramblethorn=nature",
                    "simplyswords:watching_warglaive=blood",
                    "simplyswords:toxic_longsword=nature",
                    "simplyswords:emberblade=fire",
                    "simplyswords:hearthflame=fire",
                    "simplyswords:soulkeeper=blood",
                    "simplyswords:twisted_blade=blood",
                    "simplyswords:soulstealer=blood",
                    "simplyswords:soulrender=blood",
                    "simplyswords:soulstalker=eldritch",
                    "simplyswords:soulpyre=blood",
                    "simplyswords:frostfall=ice",
                    "simplyswords:molten_edge=fire",
                    "simplyswords:livyatan=ice|lightning",
                    "simplyswords:icewhisper=ice",
                    "simplyswords:arcanethyst=eldritch",
                    "simplyswords:thunderbrand=lightning",
                    "simplyswords:mjolnir=lightning",
                    "simplyswords:slumbering_lichblade=blood",
                    "simplyswords:waking_lichblade=blood",
                    "simplyswords:awakened_lichblade=blood",
                    "simplyswords:shadowsting=ender",
                    "simplyswords:righteous_relic=fire|holy",
                    "simplyswords:sunfire=fire|holy",
                    "simplyswords:tainted_relic=eldritch",
                    "simplyswords:harbinger=eldritch",
                    "simplyswords:whisperwind=evocation",
                    "simplyswords:dreadwhisper=eldritch",
                    "simplyswords:emberlash=fire",
                    "simplyswords:waxweaver=fire",
                    "simplyswords:hiveheart=nature",
                    "simplyswords:stars_edge=ender",
                    "simplyswords:wickpiercer=fire",
                    "simplyswords:gloampiercer=eldritch",
                    "simplyswords:tempest=fire|ice",
                    "simplyswords:flamewind=fire",
                    "simplyswords:magiscythe=ender",
                    "simplyswords:enigma=evocation",
                    "simplyswords:magispear=evocation",
                    "simplyswords:magiblade=eldritch",
                    "simplyswords:caelestis=eldritch",
                    "simplyswords:dawnquiver=holy",
                    "simplyswords:riftmane=evocation",
                    "simplyswords:wraithfang=ender",
                    "simplyswords:wraithmaw=ender",
                    "simplyswords:bloodwake=blood",
                    "simplyswords:chompolotl=nature",
                    "simplyswords:dreadtide=eldritch"), () -> "", o -> o instanceof String);
        SPELL_MELEE_ITEMS = b.comment(
                "Other weapons that qualify when they themselves carry an irons_spellbooks:<school>_spell_power modifier: \"modid:item\", \"modid:*\" or \"#modid:tag\".")
                .defineListAllowEmpty("weapons", List.of("simplyswords:*"), () -> "", o -> o instanceof String);
        SPELL_MELEE_LODESTONE = b.comment(
                "With Lodestone installed, the magic damage is dealt as Lodestone Magic Damage: for that hit it is added to the player's lodestone:magic_damage,",
                "so Lodestone deals it (minecraft:magic) together with Magic Damage from gear; Magic Resistance / Proficiency apply.",
                "Off, or without Lodestone: dealt separately as minecraft:indirect_magic at the end of the tick.")
                .define("useLodestone", true);
        b.pop();

        b.push("crit");
        DISABLE_JUMP_CRIT = b.comment(
                "Turns off vanilla jump crits (falling melee hits x1.5, and Apothic Attributes' crit_damage override of them).",
                "Melee crits then only come from Apothic Attributes' own roll: apothic_attributes:crit_chance / crit_damage.")
                .define("disableJumpCrit", true);
        LODESTONE_MAGIC_CRIT = b.comment(
                "Lodestone Magic Damage (lodestone:magic_damage, including the spell melee damage of Simply Swords uniques) can crit with Apothic Attributes crits.",
                "Off: those magic hits never crit.")
                .define("lodestoneMagicCanCrit", false);
        BLEED_CAN_CRIT = b.comment("Simply Swords Bleed damage can crit with Apothic Attributes crits. Off: bleed ticks never crit.")
                .define("bleedCanCrit", false);
        APOTHIC_CRIT_EFFECT = b.comment(
                "Apothic Attributes crits look like jump crits: the vanilla crit sound and crit star particles instead of Apothic's own crit particle,",
                "and damage number mods (Shatterpoint, Target Dummy) show them as crits. Disabled jump crits no longer show as crits there either.")
                .define("apothicCritEffect", true);
        SPELL_CRIT_EFFECT = b.comment(
                "GTBCS Spell Lib spell crits look like jump crits: the vanilla crit sound and crit star particles,",
                "and damage number mods (Shatterpoint yellow numbers, Target Dummy \"damage (Nx)\") show them as crits.")
                .define("spellCritEffect", true);
        SPELL_CRIT_FROM_APOTHIC = b.comment(
                "GTBCS Spell Lib spell crits follow Apothic Attributes' crits: every player gets",
                "gtbcs_spell_lib:spell_crit_chance + apothic_attributes:crit_chance and gtbcs_spell_lib:spell_crit_damage + (apothic_attributes:crit_damage - 1).",
                "Defaults: 5% chance, x1.5 damage, same as melee; gear with spell crit still adds on top. Apothic's own crit roll then skips Iron's Spellbooks spells,",
                "so a spell never crits twice.")
                .define("spellCritFromApothic", true);
        b.pop();

        SPEC = b.build();
    }

    private ParryConfig() {
    }
}

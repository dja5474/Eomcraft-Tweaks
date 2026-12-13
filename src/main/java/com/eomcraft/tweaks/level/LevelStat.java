package com.eomcraft.tweaks.level;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.registries.ForgeRegistries;

public enum LevelStat {
    HEALTH(
        "health", "minecraft:generic.max_health", "7c1e4b2a-9f3d-4e6a-8b5c-2d9f1a3e6b01", "gui.eomcraft_tweaks.stat_health", () -> LevelConfig.HEALTH_PER_POINT
    ),
    ATTACK_DAMAGE(
        "attack_damage",
        "minecraft:generic.attack_damage",
        "7c1e4b2a-9f3d-4e6a-8b5c-2d9f1a3e6b02",
        "gui.eomcraft_tweaks.stat_damage",
        () -> LevelConfig.DAMAGE_PER_POINT
    ),
    ARROW_DAMAGE(
        "arrow_damage",
        "ranged_weapon:damage",
        "7c1e4b2a-9f3d-4e6a-8b5c-2d9f1a3e6b05",
        "gui.eomcraft_tweaks.stat_arrow_damage",
        () -> LevelConfig.ARROW_DAMAGE_PER_POINT
    ),
    SPELL_POWER(
        "spell_power",
        "irons_spellbooks:spell_power",
        "7c1e4b2a-9f3d-4e6a-8b5c-2d9f1a3e6b03",
        "gui.eomcraft_tweaks.stat_spell_power",
        () -> LevelConfig.SPELL_POWER_PER_POINT
    ),
    MAX_MANA(
        "max_mana", "irons_spellbooks:max_mana", "7c1e4b2a-9f3d-4e6a-8b5c-2d9f1a3e6b04", "gui.eomcraft_tweaks.stat_mana", () -> LevelConfig.MAX_MANA_PER_POINT
    );

    public final String key;
    public final ResourceLocation attributeId;
    public final UUID modifierId;
    public final String langKey;
    private final Supplier<DoubleValue> perPoint;

    LevelStat(String key, String attributeId, String modifierId, String langKey, Supplier<DoubleValue> perPoint) {
        this.key = key;
        this.attributeId = new ResourceLocation(attributeId);
        this.modifierId = UUID.fromString(modifierId);
        this.langKey = langKey;
        this.perPoint = perPoint;
    }

    public Attribute attribute() {
        return (Attribute)ForgeRegistries.ATTRIBUTES.getValue(this.attributeId);
    }

    public boolean available() {
        return ForgeRegistries.ATTRIBUTES.containsKey(this.attributeId);
    }

    public double perPoint() {
        return (Double)this.perPoint.get().get();
    }

    public static LevelStat byIndex(int index) {
        LevelStat[] all = values();
        return index >= 0 && index < all.length ? all[index] : null;
    }
}

package com.eomcraft.tweaks.server;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Attribute mirroring: other mods' attributes are mirrored onto the attribute that is actually used, every player
 * tick (their modifiers only, not their base values). Mirrors are transient modifiers named {@value #MIRROR_NAME}.
 * <ul>
 *   <li>gtbcs_spell_lib:spell_crit_chance -> brutality:critical_strike_chance, same operation and amount
 *       (both use "1.0 = 0%").</li>
 *   <li>gtbcs_spell_lib:spell_crit_damage -> brutality:critical_strike_damage (MULTIPLY_BASE -> ADDITION)</li>
 *   <li>attributeslib:crit_chance -> brutality:critical_strike_chance (MULTIPLY_BASE -> ADDITION)</li>
 *   <li>attributeslib:crit_damage -> brutality:critical_strike_damage (MULTIPLY_BASE -> ADDITION)</li>
 *   <li>attributeslib:arrow_damage -> ranged_weapon:damage: +x% stays +x% of the bow's damage
 *       (ADDITION / MULTIPLY_BASE -> MULTIPLY_BASE, MULTIPLY_TOTAL as-is).</li>
 *   <li>attributeslib:arrow_velocity -> ranged_weapon:velocity: +x% = +x% of a vanilla full draw speed (3.0),
 *       i.e. ADDITION of 3 * x.</li>
 * </ul>
 * Brutality's crit attributes are the single source of crits; the source attributes themselves no longer act
 * (see compat.SpellCritCompat and mixin.ApothCritMixin, which also stops Apothic's own arrow damage / velocity).
 */
@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE)
public final class CritAttributes {
    private static final String MIRROR_NAME = "eomcraft_tweaks crit mirror";
    private static final ResourceLocation RANGED_DAMAGE = new ResourceLocation("ranged_weapon", "damage");
    private static final ResourceLocation RANGED_VELOCITY = new ResourceLocation("ranged_weapon", "velocity");
    /** Vanilla bow full draw arrow speed: arrow_velocity percentages are relative to it. */
    private static final double VANILLA_ARROW_SPEED = 3.0;

    private static final Source[] SOURCES = {
        new Source(new ResourceLocation("gtbcs_spell_lib", "spell_crit_chance"), BowDamage.CRIT_CHANCE_ATTR, Mapping.SAME),
        new Source(new ResourceLocation("gtbcs_spell_lib", "spell_crit_damage"), BowDamage.CRIT_DAMAGE_ATTR, Mapping.BASE_TO_ADDITION),
        new Source(new ResourceLocation("attributeslib", "crit_chance"), BowDamage.CRIT_CHANCE_ATTR, Mapping.BASE_TO_ADDITION),
        new Source(new ResourceLocation("attributeslib", "crit_damage"), BowDamage.CRIT_DAMAGE_ATTR, Mapping.BASE_TO_ADDITION),
        new Source(new ResourceLocation("attributeslib", "arrow_damage"), RANGED_DAMAGE, Mapping.PERCENT_OF_TARGET),
        new Source(new ResourceLocation("attributeslib", "arrow_velocity"), RANGED_VELOCITY, Mapping.PERCENT_OF_ARROW_SPEED)
    };
    private static final ResourceLocation[] TARGETS = {
        BowDamage.CRIT_CHANCE_ATTR, BowDamage.CRIT_DAMAGE_ATTR, RANGED_DAMAGE, RANGED_VELOCITY
    };

    private enum Mapping {
        SAME,
        BASE_TO_ADDITION,
        PERCENT_OF_TARGET,
        PERCENT_OF_ARROW_SPEED;

        Operation operation(Operation op) {
            return switch (this) {
                case SAME -> op;
                case BASE_TO_ADDITION -> op == Operation.MULTIPLY_BASE ? Operation.ADDITION : op;
                case PERCENT_OF_TARGET -> op == Operation.MULTIPLY_TOTAL ? op : Operation.MULTIPLY_BASE;
                case PERCENT_OF_ARROW_SPEED -> Operation.ADDITION;
            };
        }

        double amount(double amount) {
            return this == PERCENT_OF_ARROW_SPEED ? amount * VANILLA_ARROW_SPEED : amount;
        }
    }

    private record Source(ResourceLocation id, ResourceLocation target, Mapping mapping) {
    }

    private CritAttributes() {
    }

    public static Attribute chance() {
        return ForgeRegistries.ATTRIBUTES.getValue(BowDamage.CRIT_CHANCE_ATTR);
    }

    public static Attribute damage() {
        return ForgeRegistries.ATTRIBUTES.getValue(BowDamage.CRIT_DAMAGE_ATTR);
    }

    /** Attribute value, or {@code fallback} if the entity does not have that attribute. */
    public static double value(LivingEntity entity, Attribute attribute, double fallback) {
        AttributeInstance instance = attribute == null ? null : entity.getAttribute(attribute);
        return instance == null ? fallback : instance.getValue();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase != Phase.END || event.player.level().isClientSide) {
            return;
        }
        for (ResourceLocation target : TARGETS) {
            sync(event.player, target);
        }
    }

    private static void sync(LivingEntity entity, ResourceLocation targetId) {
        Attribute target = ForgeRegistries.ATTRIBUTES.getValue(targetId);
        AttributeInstance to = target == null ? null : entity.getAttribute(target);
        if (to == null) {
            return;
        }

        Map<UUID, AttributeModifier> wanted = new HashMap<>();
        for (Source source : SOURCES) {
            if (!source.target().equals(targetId)) {
                continue;
            }
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(source.id());
            AttributeInstance from = attribute == null ? null : entity.getAttribute(attribute);
            if (from == null) {
                continue;
            }
            for (AttributeModifier m : from.getModifiers()) {
                Operation op = source.mapping().operation(m.getOperation());
                UUID id = UUID.nameUUIDFromBytes((MIRROR_NAME + "|" + source.id() + "|" + m.getId()).getBytes(StandardCharsets.UTF_8));
                wanted.put(id, new AttributeModifier(id, MIRROR_NAME, source.mapping().amount(m.getAmount()), op));
            }
        }

        // Drop mirrors whose source is gone or changed.
        for (AttributeModifier m : to.getModifiers().toArray(new AttributeModifier[0])) {
            if (MIRROR_NAME.equals(m.getName())) {
                AttributeModifier w = wanted.get(m.getId());
                if (w == null || w.getAmount() != m.getAmount() || w.getOperation() != m.getOperation()) {
                    to.removeModifier(m.getId());
                } else {
                    wanted.remove(m.getId());
                }
            }
        }
        for (AttributeModifier m : wanted.values()) {
            to.addTransientModifier(m);
        }
    }
}

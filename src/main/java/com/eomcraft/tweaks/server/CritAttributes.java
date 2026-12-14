package com.eomcraft.tweaks.server;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

    private static final Operation[] OPERATIONS = Operation.values();
    /** 플레이어별 마지막으로 맞춘 상태의 지문. 바뀌지 않았으면 그 틱은 아무것도 하지 않는다. */
    private static final Map<Player, int[]> FINGERPRINTS = new WeakHashMap<>();
    /** 등록된 속성은 게임 중에 바뀌지 않으므로 한 번만 찾아 둔다. */
    private static volatile Attribute[] sourceAttributes;
    private static volatile Attribute[] targetAttributes;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase != Phase.END || event.player.level().isClientSide) {
            return;
        }

        Player player = event.player;
        resolve();
        int fingerprint = fingerprint(player);
        int[] last = FINGERPRINTS.computeIfAbsent(player, p -> new int[]{fingerprint + 1});
        if (last[0] == fingerprint) {
            return;
        }

        for (int i = 0; i < TARGETS.length; i++) {
            sync(player, i);
        }
        last[0] = fingerprint(player);
    }

    private static void resolve() {
        if (targetAttributes != null) {
            return;
        }
        Attribute[] sources = new Attribute[SOURCES.length];
        for (int i = 0; i < SOURCES.length; i++) {
            sources[i] = ForgeRegistries.ATTRIBUTES.getValue(SOURCES[i].id());
        }
        Attribute[] targets = new Attribute[TARGETS.length];
        for (int i = 0; i < TARGETS.length; i++) {
            targets[i] = ForgeRegistries.ATTRIBUTES.getValue(TARGETS[i]);
        }
        sourceAttributes = sources;
        targetAttributes = targets;
    }

    /** 원본 속성의 수정치와 대상 속성의 미러를 모두 반영한 해시. 할당 없이 계산한다. */
    private static int fingerprint(LivingEntity entity) {
        int hash = 1;
        hash = hashModifiers(entity, sourceAttributes, hash, false);
        return hashModifiers(entity, targetAttributes, hash, true);
    }

    private static int hashModifiers(LivingEntity entity, Attribute[] attributes, int hash, boolean mirrorsOnly) {
        for (Attribute attribute : attributes) {
            AttributeInstance instance = attribute == null ? null : entity.getAttribute(attribute);
            hash = hash * 31 + (instance == null ? 0 : 1);
            if (instance == null) {
                continue;
            }
            for (Operation op : OPERATIONS) {
                for (AttributeModifier m : instance.getModifiers(op)) {
                    if (!mirrorsOnly || MIRROR_NAME.equals(m.getName())) {
                        hash = hash * 31 + m.getId().hashCode();
                        hash = hash * 31 + Double.hashCode(m.getAmount());
                        hash = hash * 31 + op.ordinal();
                    }
                }
            }
        }
        return hash;
    }

    /** 원본 수정치 id에서 미러 id를 만든다(원본 종류마다 다른 값으로 섞음). */
    private static UUID mirrorId(int sourceIndex, UUID source) {
        long salt = 0x9E3779B97F4A7C15L * (sourceIndex + 1);
        return new UUID(source.getMostSignificantBits() ^ salt, source.getLeastSignificantBits() ^ Long.rotateLeft(salt, 29));
    }

    private static void sync(LivingEntity entity, int targetIndex) {
        Attribute target = targetAttributes[targetIndex];
        AttributeInstance to = target == null ? null : entity.getAttribute(target);
        if (to == null) {
            return;
        }

        ResourceLocation targetId = TARGETS[targetIndex];
        Map<UUID, AttributeModifier> wanted = new HashMap<>();
        for (int i = 0; i < SOURCES.length; i++) {
            Source source = SOURCES[i];
            if (!source.target().equals(targetId)) {
                continue;
            }
            Attribute attribute = sourceAttributes[i];
            AttributeInstance from = attribute == null ? null : entity.getAttribute(attribute);
            if (from == null) {
                continue;
            }
            for (Operation fromOp : OPERATIONS) {
                for (AttributeModifier m : from.getModifiers(fromOp)) {
                    UUID id = mirrorId(i, m.getId());
                    wanted.put(id, new AttributeModifier(id, MIRROR_NAME, source.mapping().amount(m.getAmount()), source.mapping().operation(fromOp)));
                }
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

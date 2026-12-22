package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.util.ItemFilter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 마법 근접 피해: Iron's Spellbooks 학파가 정해진 무기(Simply Swords 유니크 등)를 들면
 * 무기 공격력 x ratio(기본 0.5) x 주문력만큼 마법 피해를 준다.
 * 주문력 = irons_spellbooks:spell_power x 그 무기 학파의 &lt;school&gt;_spell_power (Iron's 주문 피해와 같은 곱, 기본 1.0 = 100%).
 * 학파가 여럿이면 플레이어의 학파 주문력이 가장 높은 쪽을 쓴다.
 *
 * <ul>
 *   <li>Lodestone이 있으면 (기본): 그 값을 플레이어의 lodestone:magic_damage 속성으로 준다 (무기를 드는 동안, 매 틱 갱신).
 *       Lodestone이 근접 타격마다 그 속성값만큼 마법 피해(minecraft:magic)를 넣으므로 공격 충전량·마법 저항·마법 숙련도가
 *       Lodestone 방식 그대로 적용되고, 장비의 Lodestone 마법 피해와 합쳐진다.</li>
 *   <li>Lodestone이 없거나 끄면: 근접 타격이 실제로 들어갈 때마다 같은 값(충전량 반영)을 서버 틱 끝에
 *       minecraft:indirect_magic 피해로 따로 넣는다. 무적 시간 판정 전에 오는 LivingIncomingDamageEvent가 아니라
 *       LivingDamageEvent.Pre에서 확인하므로 막힌 타격에는 넣지 않는다.</li>
 * </ul>
 * Iron's Spellbooks 속성은 레지스트리 아이디로 찾으므로 그 모드가 없으면 아무 일도 하지 않는다.
 */
@EventBusSubscriber(modid = EomcraftTweaks.MOD_ID)
public final class SpellMelee {
    private static final String IRONS = "irons_spellbooks";
    private static final String SUFFIX = "_spell_power";

    private static final ResourceLocation LODESTONE_MAGIC_DAMAGE = ResourceLocation.fromNamespaceAndPath("lodestone", "magic_damage");
    private static final ResourceLocation MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(EomcraftTweaks.MOD_ID, "spell_melee");

    /** (Lodestone 없음) 계산은 끝났지만 아직 무적 시간 판정을 통과하지 않은 공격 (대상 → 공격). */
    private static final Map<LivingEntity, Pending> INCOMING = new IdentityHashMap<>();
    /** (Lodestone 없음) 서버 틱 끝에 넣을 추가 피해. */
    private static final List<Pending> PENDING = new ArrayList<>();
    /** (Lodestone 없음) 추가 마법 피해를 넣는 중인지 (Apothic 치명타가 다시 굴리지 않게, server.ApothicCrits). */
    private static boolean applying;

    private static Holder<Attribute> lodestoneMagicDamage;
    private static boolean lodestoneResolved;

    private static List<? extends String> parsedFrom;
    private static Map<ResourceLocation, List<String>> schoolMap = Map.of();

    private SpellMelee() {
    }

    /** 이 모드가 따로 넣는 마법 근접 추가 피해 타격인지 (Lodestone이 없을 때). */
    public static boolean isBonusHit(DamageSource source) {
        return applying;
    }

    // ---- 계산 ----

    private static Map<ResourceLocation, List<String>> schoolMap() {
        List<? extends String> entries = ParryConfig.SPELL_MELEE_SCHOOLS.get();
        if (entries != parsedFrom) {
            Map<ResourceLocation, List<String>> map = new HashMap<>();
            for (String entry : entries) {
                int eq = entry.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                ResourceLocation id = ResourceLocation.tryParse(entry.substring(0, eq).trim());
                if (id == null) {
                    continue;
                }
                List<String> schools = new ArrayList<>();
                for (String school : entry.substring(eq + 1).split("\\|")) {
                    if (!school.isBlank()) {
                        schools.add(school.trim());
                    }
                }
                if (!schools.isEmpty()) {
                    map.put(id, schools);
                }
            }
            schoolMap = map;
            parsedFrom = entries;
        }
        return schoolMap;
    }

    private static Set<String> schools(ItemStack weapon) {
        Set<String> schools = new LinkedHashSet<>();
        List<String> configured = schoolMap().get(BuiltInRegistries.ITEM.getKey(weapon.getItem()));
        if (configured != null) {
            schools.addAll(configured);
        }

        if (ItemFilter.matchesAny(ParryConfig.SPELL_MELEE_ITEMS.get(), weapon.getItem())) {
            weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> attribute.unwrapKey().ifPresent(key -> {
                ResourceLocation id = key.location();
                if (id.getNamespace().equals(IRONS) && id.getPath().endsWith(SUFFIX)) {
                    String school = id.getPath().substring(0, id.getPath().length() - SUFFIX.length());
                    if (!school.isEmpty()) {
                        schools.add(school);
                    }
                }
            }));
        }
        return schools;
    }

    /** irons_spellbooks:&lt;path&gt; 값. 속성이 없으면 NaN. */
    private static double power(Player player, String path) {
        ResourceLocation id = ResourceLocation.tryBuild(IRONS, path);
        if (id == null) {
            return Double.NaN;
        }
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(id).orElse(null);
        if (attribute == null) {
            return Double.NaN;
        }
        AttributeInstance instance = player.getAttribute(attribute);
        return instance == null ? Double.NaN : instance.getValue();
    }

    /** 주문력 = spell_power x 가장 높은 학파 주문력. 학파 무기가 아니면 NaN. */
    private static double spellPower(Player player, ItemStack weapon) {
        if (weapon.isEmpty()) {
            return Double.NaN;
        }
        double schoolPower = Double.NaN;
        for (String school : schools(weapon)) {
            double power = power(player, school + SUFFIX);
            if (!Double.isNaN(power) && (Double.isNaN(schoolPower) || power > schoolPower)) {
                schoolPower = power;
            }
        }
        if (Double.isNaN(schoolPower)) {
            return Double.NaN;
        }
        double spellPower = power(player, "spell_power");
        return schoolPower * (Double.isNaN(spellPower) ? 1.0D : spellPower);
    }

    /**
     * 무기 공격력 = 툴팁의 공격 피해: 플레이어 기본 공격력 + 무기의 공격 피해 수정치
     * (다른 장비·효과의 공격력은 넣지 않는다).
     */
    private static double weaponDamage(Player player, ItemStack weapon) {
        double[] add = {player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), 0.0D, 1.0D};
        weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE)) {
                switch (modifier.operation()) {
                    case ADD_VALUE -> add[0] += modifier.amount();
                    case ADD_MULTIPLIED_BASE -> add[1] += modifier.amount();
                    case ADD_MULTIPLIED_TOTAL -> add[2] *= 1.0D + modifier.amount();
                }
            }
        });
        return add[0] * (1.0D + add[1]) * add[2];
    }

    /** 무기를 든 플레이어의 마법 근접 피해 (충전량 반영 전). 학파 무기가 아니면 0. */
    private static double magicDamage(Player player) {
        ItemStack weapon = player.getMainHandItem();
        double power = spellPower(player, weapon);
        if (Double.isNaN(power)) {
            return 0.0D;
        }
        return Math.max(0.0D, weaponDamage(player, weapon) * ParryConfig.SPELL_MELEE_RATIO.get() * power);
    }

    // ---- Lodestone: lodestone:magic_damage 속성 ----

    private static Holder<Attribute> lodestoneAttribute() {
        if (!lodestoneResolved) {
            lodestoneMagicDamage = BuiltInRegistries.ATTRIBUTE.getHolder(LODESTONE_MAGIC_DAMAGE).orElse(null);
            lodestoneResolved = true;
        }
        return lodestoneMagicDamage;
    }

    private static boolean useLodestone() {
        return ParryConfig.SPELL_MELEE_LODESTONE.get() && lodestoneAttribute() != null;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            updateLodestone(player);
        }
    }

    /** 플레이어의 lodestone:magic_damage 수정치를 지금 든 무기에 맞춘다. */
    private static void updateLodestone(Player player) {
        Holder<Attribute> attribute = lodestoneAttribute();
        AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        double amount = ParryConfig.SPELL_MELEE.get() && ParryConfig.SPELL_MELEE_LODESTONE.get() ? magicDamage(player) : 0.0D;
        AttributeModifier current = instance.getModifier(MODIFIER_ID);
        if (amount <= 0.0D) {
            if (current != null) {
                instance.removeModifier(MODIFIER_ID);
            }
        } else if (current == null || current.amount() != amount) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER_ID, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    // ---- Lodestone 없음: 따로 넣는 indirect_magic ----

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) {
            return;
        }
        // 이전 공격이 무적 시간 등으로 막혀 남은 값은 버린다.
        INCOMING.remove(target);
        if (!ParryConfig.SPELL_MELEE.get()) {
            return;
        }

        DamageSource source = event.getSource();
        if (!source.is(DamageTypes.PLAYER_ATTACK)
                || !(source.getEntity() instanceof Player player)
                || source.getDirectEntity() != player
                || target == player) {
            return;
        }
        if (useLodestone()) {
            // 무기를 바꾼 바로 그 틱에도 맞는 값으로 Lodestone(LivingDamageEvent.Post)이 읽게 한다.
            updateLodestone(player);
            return;
        }
        // 충전량: Lodestone과 같이 getAttackStrengthScale (NeoForge는 타격이 끝난 뒤에 초기화한다).
        float amount = (float) (magicDamage(player) * player.getAttackStrengthScale(0.0F));
        if (amount > 0.0F) {
            INCOMING.put(target, new Pending(target, player, source, amount));
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || INCOMING.isEmpty()) {
            return;
        }
        Pending hit = INCOMING.get(target);
        if (hit != null && hit.source() == event.getSource()) {
            INCOMING.remove(target);
            PENDING.add(hit);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        INCOMING.clear();
        if (PENDING.isEmpty()) {
            return;
        }
        List<Pending> hits = new ArrayList<>(PENDING);
        PENDING.clear();

        for (Pending hit : hits) {
            LivingEntity target = hit.target();
            Player player = hit.player();
            if (!target.isAlive() || player.isRemoved() || target.level() != player.level()) {
                continue;
            }
            DamageSource magic = target.damageSources().indirectMagic(player, player);
            int invulnerableTime = target.invulnerableTime;
            float lastHurt = target.lastHurt;
            target.invulnerableTime = 0;
            applying = true;
            try {
                target.hurt(magic, hit.amount());
            } finally {
                applying = false;
            }
            if (target.isAlive()) {
                target.invulnerableTime = invulnerableTime;
                target.lastHurt = lastHurt;
            }
        }
    }

    private record Pending(LivingEntity target, Player player, DamageSource source, float amount) {
    }
}

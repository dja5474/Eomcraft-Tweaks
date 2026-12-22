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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 마법 근접 피해: Iron's Spellbooks 학파가 정해진 무기(Simply Swords 유니크 등)로 때리면
 * 근접 피해 x ratio x (주문력 보너스 + 학파 주문력 보너스)만큼 minecraft:indirect_magic 피해를 더 준다.
 *
 * <p>1.20.1 판은 LivingHurtEvent(무적 시간 판정 뒤, 방어구 적용 전) 하나로 처리했다. 1.21.1 NeoForge에는 그 이벤트가 없어서
 * 둘로 나눈다.
 * <ul>
 *   <li>{@link LivingIncomingDamageEvent}(LOWEST): 다른 모드가 바꾼 뒤의 방어구 적용 전 피해로 추가 피해를 계산해 둔다.
 *       이 이벤트는 무적 시간 판정 전에 오므로 여기서 바로 추가 피해를 예약하지 않는다.</li>
 *   <li>{@link LivingDamageEvent.Pre}: 같은 공격이 무적 시간·방패를 통과해 실제로 들어갈 때만 예약한다.</li>
 * </ul>
 * 추가 피해를 넣는 방법:
 * <ul>
 *   <li>Lodestone이 있으면 (기본): 그 타격 동안만 플레이어의 lodestone:magic_damage에 추가 피해를 더한다. Lodestone이
 *       LivingDamageEvent.Post에서 그 값으로 마법 피해(minecraft:magic)를 넣으므로 마법 저항·마법 숙련도가 적용되고,
 *       장비의 Lodestone 마법 피해와 한 번의 타격으로 합쳐진다. Lodestone은 공격 충전량을 다시 곱하므로 그만큼 나눠 둔다
 *       (추가 피해는 이미 충전량이 반영된 근접 피해에서 계산했다).</li>
 *   <li>Lodestone이 없거나 끄면: 서버 틱 끝에 minecraft:indirect_magic 피해를 무적 시간을 무시하고 넣는다
 *       (근접 타격의 무적 시간·lastHurt는 되돌린다).</li>
 * </ul>
 * Iron's Spellbooks 속성은 레지스트리 아이디로 찾으므로 그 모드가 없으면 아무 일도 하지 않는다.
 */
@EventBusSubscriber(modid = EomcraftTweaks.MOD_ID)
public final class SpellMelee {
    private static final String IRONS = "irons_spellbooks";
    private static final String SUFFIX = "_spell_power";

    /** 계산은 끝났지만 아직 무적 시간 판정을 통과하지 않은 공격 (대상 → 공격). */
    private static final Map<LivingEntity, Pending> INCOMING = new IdentityHashMap<>();
    /** 서버 틱 끝에 넣을 추가 피해. */
    private static final List<Pending> PENDING = new ArrayList<>();

    private static final ResourceLocation LODESTONE_MAGIC_DAMAGE = ResourceLocation.fromNamespaceAndPath("lodestone", "magic_damage");
    private static final ResourceLocation LODESTONE_MODIFIER = ResourceLocation.fromNamespaceAndPath(EomcraftTweaks.MOD_ID, "spell_melee");
    /** Lodestone 공격 충전량이 이보다 낮으면 나누지 않는다 (거의 0으로 나누지 않게). */
    private static final float MIN_ATTACK_STRENGTH = 0.05F;

    /** 추가 마법 피해를 넣는 중인지 (Apothic 치명타가 다시 굴리지 않게, server.ApothicCrits). */
    private static boolean applying;
    /** lodestone:magic_damage에 추가 피해를 더해 둔 타격 (그 타격의 LivingDamageEvent.Post가 끝나면 뺀다). */
    private static Pending lodestoneHit;
    private static Holder<Attribute> lodestoneMagicDamage;
    private static boolean lodestoneResolved;

    private static List<? extends String> parsedFrom;
    private static Map<ResourceLocation, List<String>> schoolMap = Map.of();

    private SpellMelee() {
    }

    /** 마법 근접 추가 피해 타격인지: 이 모드가 넣는 indirect_magic, 또는 Lodestone이 더해 둔 값으로 넣는 magic. */
    public static boolean isBonusHit(DamageSource source) {
        if (applying) {
            return true;
        }
        Pending hit = lodestoneHit;
        return hit != null && source.is(DamageTypes.MAGIC) && source.getEntity() == hit.player();
    }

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
        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty()) {
            return;
        }

        boolean hasSchool = false;
        double schoolBonus = Double.NEGATIVE_INFINITY;
        for (String candidate : schools(weapon)) {
            double bonus = bonus(player, candidate + SUFFIX);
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
        float amount = (float) (event.getAmount() * ParryConfig.SPELL_MELEE_RATIO.get() * total);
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
            if (!applyLodestone(hit)) {
                PENDING.add(hit);
            }
        }
    }

    /** Lodestone 마법 피해로 넣는다. Lodestone이 없거나 설정에서 끄면 false (틱 끝에 직접 넣는다). */
    private static boolean applyLodestone(Pending hit) {
        if (!ParryConfig.SPELL_MELEE_LODESTONE.get()) {
            return false;
        }
        if (!lodestoneResolved) {
            lodestoneMagicDamage = BuiltInRegistries.ATTRIBUTE.getHolder(LODESTONE_MAGIC_DAMAGE).orElse(null);
            lodestoneResolved = true;
        }
        AttributeInstance instance = lodestoneMagicDamage == null ? null : hit.player().getAttribute(lodestoneMagicDamage);
        if (instance == null) {
            return false;
        }
        clearLodestone();
        float strength = hit.player().getAttackStrengthScale(0.0F);
        double amount = strength >= MIN_ATTACK_STRENGTH ? hit.amount() / strength : hit.amount();
        instance.addOrUpdateTransientModifier(new AttributeModifier(LODESTONE_MODIFIER, amount, AttributeModifier.Operation.ADD_VALUE));
        lodestoneHit = hit;
        return true;
    }

    /** Lodestone(NORMAL)이 마법 피해를 넣은 뒤 더해 둔 값을 뺀다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamagePost(LivingDamageEvent.Post event) {
        Pending hit = lodestoneHit;
        if (hit != null && event.getEntity() == hit.target() && event.getSource() == hit.source()) {
            clearLodestone();
        }
    }

    private static void clearLodestone() {
        Pending hit = lodestoneHit;
        if (hit == null) {
            return;
        }
        lodestoneHit = null;
        AttributeInstance instance = lodestoneMagicDamage == null ? null : hit.player().getAttribute(lodestoneMagicDamage);
        if (instance != null) {
            instance.removeModifier(LODESTONE_MODIFIER);
        }
    }

    /** irons_spellbooks:<path> - 100%. 속성이 없으면 NaN. */
    private static double bonus(Player player, String path) {
        ResourceLocation id = ResourceLocation.tryBuild(IRONS, path);
        if (id == null) {
            return Double.NaN;
        }
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(id).orElse(null);
        if (attribute == null) {
            return Double.NaN;
        }
        AttributeInstance instance = player.getAttribute(attribute);
        return instance == null ? Double.NaN : instance.getValue() - 1.0D;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        INCOMING.clear();
        // 피해가 중간에 취소돼 Post가 오지 않은 경우.
        clearLodestone();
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

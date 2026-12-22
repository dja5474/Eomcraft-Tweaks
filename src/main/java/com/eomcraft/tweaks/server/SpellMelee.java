package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.util.ItemFilter;
import java.util.ArrayList;
import java.util.HashMap;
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
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 마법 근접 피해: Iron's Spellbooks 학파가 정해진 무기(Simply Swords 유니크 등)로 때리면
 * 입힌 근접 피해 x ratio(기본 0.5) x 주문력만큼 마법 피해를 더 준다.
 * <ul>
 *   <li>주문력 = irons_spellbooks:spell_power x 그 무기 학파의 &lt;school&gt;_spell_power (Iron's 주문 피해와 같은 곱, 기본 1.0 = 100%).
 *       학파가 여럿이면 플레이어의 학파 주문력이 가장 높은 쪽을 쓴다.</li>
 *   <li>플레이어에게 주문력이나 그 무기 학파의 주문력이 100%보다 높을 때만 들어간다
 *       (예: brimstone_claymore는 주문력 또는 화염 주문력이 있을 때).</li>
 *   <li>입힌 근접 피해 = 근접 타격이 실제로 들어간 피해 (LivingDamageEvent.Post: 무적 시간·방어구·흡수 뒤).
 *       막힌 타격에는 들어가지 않는다.</li>
 * </ul>
 * 넣는 방법:
 * <ul>
 *   <li>Lodestone이 있으면 (기본): 그 타격 동안만 플레이어의 lodestone:magic_damage에 더한다. Lodestone이 같은
 *       LivingDamageEvent.Post(NORMAL)에서 그 속성값만큼 마법 피해(minecraft:magic)를 넣으므로 마법 저항·마법 숙련도가 적용되고
 *       장비의 Lodestone 마법 피해와 합쳐진다. Lodestone은 공격 충전량을 다시 곱하므로 그만큼 나눠 둔다
 *       (입힌 근접 피해에 이미 충전량이 반영돼 있다).</li>
 *   <li>Lodestone이 없거나 끄면: 서버 틱 끝에 minecraft:indirect_magic 피해로 무적 시간을 무시하고 넣는다
 *       (근접 타격의 무적 시간·lastHurt는 되돌린다).</li>
 * </ul>
 * Iron's Spellbooks 속성은 레지스트리 아이디로 찾으므로 그 모드가 없으면 아무 일도 하지 않는다.
 */
@EventBusSubscriber(modid = EomcraftTweaks.MOD_ID)
public final class SpellMelee {
    private static final String IRONS = "irons_spellbooks";
    private static final String SUFFIX = "_spell_power";
    /** 주문력이 "있다"고 보는 최소 보너스 (100%와 같은 값의 계산 오차는 무시). */
    private static final double MIN_BONUS = 1.0E-4D;

    private static final ResourceLocation LODESTONE_MAGIC_DAMAGE = ResourceLocation.fromNamespaceAndPath("lodestone", "magic_damage");
    private static final ResourceLocation MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(EomcraftTweaks.MOD_ID, "spell_melee");
    /** Lodestone 공격 충전량이 이보다 낮으면 나누지 않는다 (거의 0으로 나누지 않게). */
    private static final float MIN_ATTACK_STRENGTH = 0.05F;

    /** (Lodestone 없음) 서버 틱 끝에 넣을 추가 피해. */
    private static final List<Pending> PENDING = new ArrayList<>();
    /** (Lodestone 없음) 추가 마법 피해를 넣는 중인지 (Apothic 치명타가 다시 굴리지 않게, server.ApothicCrits). */
    private static boolean applying;
    /** (Lodestone) lodestone:magic_damage에 더해 둔 플레이어. 그 타격의 Post가 끝나면 뺀다. */
    private static Player lodestonePlayer;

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

    /**
     * 주문력 배율 = spell_power x 가장 높은 학파 주문력.
     * 학파 무기가 아니거나, 주문력과 그 학파 주문력이 모두 100% 이하면 0 (마법 피해 없음).
     */
    private static double spellPower(Player player, ItemStack weapon) {
        if (weapon.isEmpty()) {
            return 0.0D;
        }
        double schoolPower = Double.NaN;
        for (String school : schools(weapon)) {
            double power = power(player, school + SUFFIX);
            if (!Double.isNaN(power) && (Double.isNaN(schoolPower) || power > schoolPower)) {
                schoolPower = power;
            }
        }
        if (Double.isNaN(schoolPower)) {
            return 0.0D;
        }
        double spellPower = power(player, "spell_power");
        if (Double.isNaN(spellPower)) {
            spellPower = 1.0D;
        }
        if (spellPower <= 1.0D + MIN_BONUS && schoolPower <= 1.0D + MIN_BONUS) {
            return 0.0D;
        }
        return Math.max(0.0D, schoolPower * spellPower);
    }

    private static Holder<Attribute> lodestoneAttribute() {
        if (!lodestoneResolved) {
            lodestoneMagicDamage = BuiltInRegistries.ATTRIBUTE.getHolder(LODESTONE_MAGIC_DAMAGE).orElse(null);
            lodestoneResolved = true;
        }
        return lodestoneMagicDamage;
    }

    // ---- 근접 타격 ----

    /** Lodestone(NORMAL)이 마법 피해 속성을 읽기 전에 이번 타격의 마법 피해를 정한다. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDamagePost(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !ParryConfig.SPELL_MELEE.get()) {
            return;
        }
        DamageSource source = event.getSource();
        if (!source.is(DamageTypes.PLAYER_ATTACK)
                || !(source.getEntity() instanceof Player player)
                || source.getDirectEntity() != player
                || target == player) {
            return;
        }
        float dealt = event.getNewDamage();
        double power = spellPower(player, player.getMainHandItem());
        float amount = (float) (dealt * ParryConfig.SPELL_MELEE_RATIO.get() * power);
        if (amount <= 0.0F) {
            return;
        }

        Holder<Attribute> attribute = ParryConfig.SPELL_MELEE_LODESTONE.get() ? lodestoneAttribute() : null;
        AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
        if (instance != null) {
            float strength = player.getAttackStrengthScale(0.0F);
            double value = strength >= MIN_ATTACK_STRENGTH ? amount / strength : amount;
            instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER_ID, value, AttributeModifier.Operation.ADD_VALUE));
            lodestonePlayer = player;
        } else {
            PENDING.add(new Pending(target, player, amount));
        }
    }

    /** Lodestone이 마법 피해를 넣은 뒤 더해 둔 값을 뺀다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamagePostEnd(LivingDamageEvent.Post event) {
        clearLodestone();
    }

    private static void clearLodestone() {
        Player player = lodestonePlayer;
        if (player == null) {
            return;
        }
        lodestonePlayer = null;
        AttributeInstance instance = lodestoneMagicDamage == null ? null : player.getAttribute(lodestoneMagicDamage);
        if (instance != null) {
            instance.removeModifier(MODIFIER_ID);
        }
    }

    // ---- Lodestone 없음: 따로 넣는 indirect_magic ----

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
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

    private record Pending(LivingEntity target, Player player, float amount) {
    }
}

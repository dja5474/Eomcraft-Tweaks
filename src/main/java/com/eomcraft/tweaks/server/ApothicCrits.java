package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Apothic Attributes 치명타를 하나뿐인 치명타로 쓴다.
 * <ul>
 *   <li>점프 치명타(바닐라 낙하 공격 x1.5)를 끈다. 근접 치명타는 Apothic의 확률 굴림(crit_chance / crit_damage)만 남는다.</li>
 *   <li>점프 치명타 효과(치명타 소리, 대상 주위의 별 파티클)는 Apothic 치명타가 터질 때 나온다 ({@code mixin.ApothCritMixin}).</li>
 *   <li>GTBCS Spell Lib 주문 치명타가 Apothic 치명타를 따라간다: 플레이어마다 매 틱 일시 수정치를 붙여
 *       spell_crit_chance += apothic crit_chance, spell_crit_damage += apothic crit_damage - 1.
 *       두 모드 모두 확률 = 값(GTBCS는 값 - 1), 피해 배율 = 값이라 그대로 더하면 된다.
 *       GTBCS 속성 값 자체가 오르므로 스탯 화면에도 보인다.</li>
 *   <li>Apothic은 공격자가 있는 모든 피해에 치명타를 굴리므로, 주문(GTBCS가 이미 굴림)과
 *       마법 근접 추가 피해(근접 타격이 이미 굴림)에는 굴리지 않게 한다 ({@code mixin.ApothCritMixin}).</li>
 * </ul>
 * 각 모드가 없으면 해당 부분은 아무 일도 하지 않는다.
 */
@EventBusSubscriber(modid = EomcraftTweaks.MOD_ID)
public final class ApothicCrits {
    private static final ResourceLocation APOTH_CHANCE = ResourceLocation.fromNamespaceAndPath("apothic_attributes", "crit_chance");
    private static final ResourceLocation APOTH_DAMAGE = ResourceLocation.fromNamespaceAndPath("apothic_attributes", "crit_damage");
    private static final ResourceLocation SPELL_CHANCE = ResourceLocation.fromNamespaceAndPath("gtbcs_spell_lib", "spell_crit_chance");
    private static final ResourceLocation SPELL_DAMAGE = ResourceLocation.fromNamespaceAndPath("gtbcs_spell_lib", "spell_crit_damage");
    private static final ResourceLocation MIRROR_ID = ResourceLocation.fromNamespaceAndPath(EomcraftTweaks.MOD_ID, "apothic_crit");

    private static final String SPELL_DAMAGE_SOURCE = "io.redspace.ironsspellbooks.damage.SpellDamageSource";
    /** 피해 출처 클래스가 Iron's Spellbooks SpellDamageSource(또는 그 하위)인지. 컴파일 의존성 없이 이름으로 확인한다. */
    private static final ClassValue<Boolean> IS_SPELL_SOURCE = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                if (c.getName().equals(SPELL_DAMAGE_SOURCE)) {
                    return true;
                }
            }
            return false;
        }
    };

    private static Boolean spellLibLoaded;
    /** 등록된 속성은 게임 중에 바뀌지 않으므로 한 번만 찾는다. */
    private static Holder<Attribute> apothChance;
    private static Holder<Attribute> apothDamage;
    private static Holder<Attribute> spellChance;
    private static Holder<Attribute> spellDamage;
    private static boolean resolved;

    private ApothicCrits() {
    }

    // ---- 점프 치명타 ----

    /** Apothic(HIGH)이 배율을 바꾼 뒤에 끈다. 클라이언트 예측과 맞도록 양쪽에서 돈다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCriticalHit(CriticalHitEvent event) {
        if (ParryConfig.DISABLE_JUMP_CRIT.get() && event.isVanillaCritical()) {
            event.setCriticalHit(false);
        }
    }

    /**
     * Apothic 치명타가 터졌을 때 (mixin.ApothCritMixin: Apothic이 자기 치명타 파티클을 보내는 순간) 점프 치명타 효과를 낸다.
     * 바닐라 Player.attack의 치명타 처리와 같다: 공격자 위치에서 치명타 소리, 대상에 CRITICAL_HIT 애니메이션(별 파티클).
     */
    public static void playCritEffect(LivingIncomingDamageEvent event) {
        if (!ParryConfig.APOTHIC_CRIT_EFFECT.get()) {
            return;
        }
        LivingEntity target = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, attacker.getSoundSource(), 1.0F, 1.0F);
        if (attacker instanceof ServerPlayer player) {
            player.crit(target);
        } else {
            level.getChunkSource().broadcastAndSend(target, new ClientboundAnimatePacket(target, ClientboundAnimatePacket.CRITICAL_HIT));
        }
    }

    // ---- 주문 치명타 ← Apothic 치명타 ----

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        resolve();
        if (spellChance == null && spellDamage == null) {
            return;
        }
        boolean enabled = ParryConfig.SPELL_CRIT_FROM_APOTHIC.get() && apothChance != null && apothDamage != null;
        // 확률: 그대로 더한다 (Apothic 기본 0.05 → 주문 치명타 기본 5%).
        mirror(player, spellChance, enabled ? player.getAttributeValue(apothChance) : 0.0D, enabled);
        // 피해: 배율 - 1을 더한다 (Apothic 기본 1.5 → GTBCS 기본 1.0이 x1.5가 된다).
        mirror(player, spellDamage, enabled ? player.getAttributeValue(apothDamage) - 1.0D : 0.0D, enabled);
    }

    private static void mirror(Player player, Holder<Attribute> target, double amount, boolean enabled) {
        AttributeInstance instance = target == null ? null : player.getAttribute(target);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(MIRROR_ID);
        if (!enabled || amount == 0.0D) {
            if (current != null) {
                instance.removeModifier(MIRROR_ID);
            }
            return;
        }
        if (current == null || current.amount() != amount) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(MIRROR_ID, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        apothChance = BuiltInRegistries.ATTRIBUTE.getHolder(APOTH_CHANCE).orElse(null);
        apothDamage = BuiltInRegistries.ATTRIBUTE.getHolder(APOTH_DAMAGE).orElse(null);
        spellChance = BuiltInRegistries.ATTRIBUTE.getHolder(SPELL_CHANCE).orElse(null);
        spellDamage = BuiltInRegistries.ATTRIBUTE.getHolder(SPELL_DAMAGE).orElse(null);
        resolved = true;
    }

    // ---- Apothic 치명타 굴림 제외 (mixin.ApothCritMixin) ----

    /** Apothic Attributes가 이 피해에 자기 치명타를 굴리면 안 되는지. */
    public static boolean skipApothicRoll(DamageSource source) {
        // 마법 근접 추가 피해: 근접 피해(이미 Apothic 치명타가 적용됨)에서 계산한 값이다.
        if (SpellMelee.isApplying()) {
            return true;
        }
        // 주문 피해: GTBCS가 Apothic 수치를 받아 이미 치명타를 굴렸다.
        return ParryConfig.SPELL_CRIT_FROM_APOTHIC.get() && spellLibLoaded() && IS_SPELL_SOURCE.get(source.getClass());
    }

    private static boolean spellLibLoaded() {
        Boolean loaded = spellLibLoaded;
        if (loaded == null) {
            loaded = ModList.get().isLoaded("gtbcs_spell_lib");
            spellLibLoaded = loaded;
        }
        return loaded;
    }
}

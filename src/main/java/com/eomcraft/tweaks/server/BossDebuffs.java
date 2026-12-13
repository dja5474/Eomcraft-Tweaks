package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class BossDebuffs {
    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, EomcraftTweaks.id("bosses"));

    public static boolean forced(LivingEntity entity, MobEffectInstance effect) {
        if (!(entity instanceof Player) && !entity.level().isClientSide) {
            if (effect.getEffect().getCategory() != MobEffectCategory.HARMFUL) {
                return false;
            } else {
                return !enabled() ? false : entity.getType().is(BOSSES);
            }
        } else {
            return false;
        }
    }

    private static boolean enabled() {
        try {
            return (Boolean)ParryConfig.BOSS_DEBUFFS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    private BossDebuffs() {
    }
}

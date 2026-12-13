package com.eomcraft.tweaks.server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;
import cpw.mods.modlauncher.api.INameMappingService;

/**
 * ranged_weapon:pull_time for bows from other mods.
 * <p>
 * Ranged Weapon API only applies pull_time inside BowItem's own releaseUsing. Bows that override releaseUsing
 * (e.g. every Too Many Bows bow) compute their draw power from the raw use ticks on the vanilla 20 tick scale.
 * For those bows the elapsed use ticks they see are rescaled by 20 / pullTicks, so full draw = pull_time seconds
 * (power, and the "pull" model / Archers auto-fire hook that read it).
 */
public final class BowPullTime {
    private static final ResourceLocation PULL_TIME = new ResourceLocation("ranged_weapon", "pull_time");
    private static final int VANILLA_PULL_TICKS = 20;
    private static final Map<Class<?>, Boolean> OVERRIDES_RELEASE = new ConcurrentHashMap<>();

    private BowPullTime() {
    }

    /** Remaining use ticks as the bow should see them. */
    public static int scaleRemaining(LivingEntity entity, ItemStack stack, int remaining) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof ProjectileWeaponItem) || stack.getItem() instanceof CrossbowItem) {
            return remaining;
        }
        if (!overridesRelease(stack.getItem().getClass())) {
            return remaining; // Ranged Weapon API handles it
        }
        int pull = pullTicks(entity);
        if (pull == VANILLA_PULL_TICKS) {
            return remaining;
        }
        int duration = stack.getUseDuration();
        long elapsed = Math.max(0, duration - remaining);
        long scaled = elapsed * VANILLA_PULL_TICKS / pull;
        return (int) Math.max(0L, duration - scaled);
    }

    /** Full draw in ticks from the entity's ranged_weapon:pull_time, or -1 / vanilla 20 if missing. */
    public static int pullTicks(LivingEntity entity) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(PULL_TIME);
        AttributeInstance instance = attribute == null ? null : entity.getAttribute(attribute);
        if (instance == null) {
            return VANILLA_PULL_TICKS;
        }
        return (int) Math.max(1L, Math.round(instance.getValue() * 20.0));
    }

    /** Whether the bow class has its own releaseUsing (so Ranged Weapon API's BowItem hook never runs). */
    private static boolean overridesRelease(Class<?> cls) {
        return OVERRIDES_RELEASE.computeIfAbsent(cls, c -> {
            String name = ObfuscationReflectionHelper.remapName(INameMappingService.Domain.METHOD, "m_5551_");
            for (Class<?> k = c; k != null && k != BowItem.class; k = k.getSuperclass()) {
                try {
                    k.getDeclaredMethod(name, ItemStack.class, Level.class, LivingEntity.class, int.class);
                    return true;
                } catch (NoSuchMethodException ignored) {
                }
            }
            return !BowItem.class.isAssignableFrom(c);
        });
    }
}

package com.eomcraft.tweaks.refine;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.util.ItemFilter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.registries.ForgeRegistries;

public final class Refining {
    private static final Map<Item, Boolean> CACHE = new ConcurrentHashMap<>();

    public static boolean canRefine(ItemStack stack) {
        return !stack.isEmpty() && CACHE.computeIfAbsent(stack.getItem(), Refining::compute);
    }

    public static void clearCache() {
        CACHE.clear();
    }

    private static boolean compute(Item item) {
        if (ItemFilter.matchesAny((List<? extends String>)ParryConfig.REFINE_EXCLUDE.get(), item)) {
            return false;
        }

        if (ItemFilter.matchesAny((List<? extends String>)ParryConfig.REFINE_INCLUDE.get(), item)) {
            return true;
        }

        if (!(item instanceof SwordItem) && !(item instanceof AxeItem) && !(item instanceof TridentItem) && !(item instanceof ProjectileWeaponItem)) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id != null) {
                String path = id.getPath();
                if (path.contains("staff") || path.contains("wand") || path.contains("scepter") || path.contains("rod_of")) {
                    return true;
                }
            }

            return !(item instanceof DiggerItem) && new ItemStack(item).getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
        } else {
            return true;
        }
    }

    private Refining() {
    }
}

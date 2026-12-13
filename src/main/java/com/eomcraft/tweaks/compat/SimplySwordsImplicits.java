package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.ParryItems;
import com.eomcraft.tweaks.SimplyWeaponItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.RegistryObject;
import net.sweenus.simplyswords.api.SimplySwordsAPI;
import net.sweenus.simplyswords.api.WeaponImplicitRegistry;

/**
 * Simply Swords 1.70+ weapon implicits for eomcraft_tweaks' stone / emerald weapons: each is registered as its
 * Simply Swords weapon type (katana -> simplyswords:katana, ...). Simply Swords applies the implicit's hit / damage
 * effects to any registered weapon; rolling and the tooltip are done by SimplyWeaponItem through this class.
 * Does nothing without Simply Swords.
 */
public final class SimplySwordsImplicits {
    private static final boolean LOADED = ModList.get().isLoaded("simplyswords");

    private SimplySwordsImplicits() {
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        if (LOADED) {
            event.enqueueWork(Impl::registerTypes);
        }
    }

    public static void roll(ItemStack stack) {
        if (LOADED) {
            Impl.roll(stack);
        }
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (LOADED) {
            Impl.appendTooltip(stack, tooltip);
        }
    }

    private static final class Impl {
        static void registerTypes() {
            for (RegistryObject<?> entry : ParryItems.WEAPONS) {
                if (entry.get() instanceof SimplyWeaponItem weapon) {
                    WeaponImplicitRegistry.registerWeaponType(weapon, new ResourceLocation("simplyswords", weapon.type.id()));
                }
            }
        }

        static void roll(ItemStack stack) {
            SimplySwordsAPI.getOrCreateWeaponImplicit(stack);
        }

        static void appendTooltip(ItemStack stack, List<Component> tooltip) {
            SimplySwordsAPI.appendWeaponImplicitTooltip(stack, tooltip);
        }
    }
}

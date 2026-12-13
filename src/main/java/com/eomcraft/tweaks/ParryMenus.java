package com.eomcraft.tweaks;

import com.eomcraft.tweaks.refine.RefineMenu;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ParryMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "eomcraft_tweaks");
    public static final RegistryObject<MenuType<RefineMenu>> REFINE = MENUS.register("refine", () -> new MenuType(RefineMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ParryMenus() {
    }
}

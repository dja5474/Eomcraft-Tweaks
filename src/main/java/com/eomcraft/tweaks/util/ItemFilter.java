package com.eomcraft.tweaks.util;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

public final class ItemFilter {
    public static boolean matches(String entry, Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null) {
            return false;
        }

        entry = entry.trim();
        if (!entry.startsWith("#")) {
            return entry.endsWith(":*") ? id.getNamespace().equals(entry.substring(0, entry.length() - 2)) : id.toString().equals(entry);
        }

        ResourceLocation tag = ResourceLocation.tryParse(entry.substring(1));
        return tag != null && item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, tag));
    }

    public static boolean matchesAny(List<? extends String> entries, Item item) {
        for (String entry : entries) {
            if (matches(entry, item)) {
                return true;
            }
        }

        return false;
    }

    private ItemFilter() {
    }
}

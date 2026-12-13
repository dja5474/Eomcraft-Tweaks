package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.ParryConfig;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE, value = Dist.CLIENT)
public final class RarityTooltip {
    private static final Set<String> MODS = Set.of("brutality", "lethality");
    private static final Set<String> LETHALITY_RARITIES = Set.of("Calamitous", "Strange");

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        if (ParryConfig.SPEC.isLoaded() && (Boolean)ParryConfig.HIDE_RARITY_LINES.get()) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
            if (id != null && MODS.contains(id.getNamespace())) {
                List<Component> lines = event.getToolTip();

                for (int i = lines.size() - 1; i >= 1; i--) {
                    if (isRarity(lines.get(i))) {
                        lines.remove(i);
                    }
                }
            }
        }
    }

    private static boolean isRarity(Component line) {
        return LETHALITY_RARITIES.contains(line.getString().trim()) || hasRarityKey(line);
    }

    private static boolean hasRarityKey(Component line) {
        if (line.getContents() instanceof TranslatableContents t) {
            String key = t.getKey();
            if (key.startsWith("rarity.") && (key.endsWith(".name") || key.startsWith("rarity.lethality."))) {
                return true;
            }

            for (Object arg : t.getArgs()) {
                if (arg instanceof Component c && hasRarityKey(c)) {
                    return true;
                }
            }
        }

        for (Component sibling : line.getSiblings()) {
            if (hasRarityKey(sibling)) {
                return true;
            }
        }

        return false;
    }

    private RarityTooltip() {
    }
}

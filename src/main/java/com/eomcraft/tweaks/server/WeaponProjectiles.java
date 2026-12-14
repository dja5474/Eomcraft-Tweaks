package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.compat.LethalityCompat;
import com.eomcraft.tweaks.util.ConfigCache;
import com.eomcraft.tweaks.util.ItemFilter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

public final class WeaponProjectiles {
    private static final int MIN_INTERVAL_TICKS = 5;
    private static final Map<ServerPlayer, Long> LAST_VOLLEY = new WeakHashMap<>();
    private static final ResourceKey<Item> EXCLUDED_GAELS = ResourceKey.create(Registries.ITEM, new ResourceLocation("lethality", "gaels_greatsword"));
    private static final ResourceKey<Item> EXCLUDED_DEVILS = ResourceKey.create(Registries.ITEM, new ResourceLocation("lethality", "devils_devastation"));
    /** 설정은 바뀔 때만 다시 해석한다. */
    private static final ConfigCache<List<? extends String>, List<WeaponProjectiles.Entry>> ENTRIES = new ConfigCache<>(() -> ParryConfig.WEAPON_PROJECTILES.get(), entries -> {
        List<WeaponProjectiles.Entry> parsed = new ArrayList<>();
        for (String raw : entries) {
            WeaponProjectiles.Entry entry = WeaponProjectiles.Entry.parse(raw);
            if (entry != null) {
                parsed.add(entry);
            }
        }
        return List.copyOf(parsed);
    });

    public static boolean isValid(Object o) {
        return o instanceof String s && WeaponProjectiles.Entry.parse(s) != null;
    }

    public static WeaponProjectiles.Entry find(Item item) {
        // 레설리티의 원래 무기는 자체 투사체가 있으므로 제외한다.
        if (item.builtInRegistryHolder().is(EXCLUDED_GAELS) || item.builtInRegistryHolder().is(EXCLUDED_DEVILS)) {
            return null;
        }
        for (WeaponProjectiles.Entry entry : ENTRIES.get()) {
            if (entry.filter.matches(item)) {
                return entry;
            }
        }
        return null;
    }

    public static void trySlash(ServerPlayer player) {
        if (LethalityCompat.isLoaded() && !player.isSpectator() && player.isAlive()) {
            ItemStack weapon = player.getMainHandItem();
            WeaponProjectiles.Entry entry = find(weapon.getItem());
            if (entry != null) {
                long now = player.level().getGameTime();
                Long last = LAST_VOLLEY.get(player);
                if (last == null || now - last >= 5L || now < last) {
                    if (!ModList.get().isLoaded("bettercombat")) {
                        if (player.getCooldowns().isOnCooldown(weapon.getItem())) {
                            return;
                        }

                        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
                        float attackSpeed = speed != null ? (float)speed.getValue() : 4.0F;
                        player.getCooldowns().addCooldown(weapon.getItem(), (int)(20.0F / attackSpeed));
                    }

                    LAST_VOLLEY.put(player, now);
                    LethalityCompat.shootVolley(entry.volley, player, weapon, entry.damageMultiplier);
                }
            }
        }
    }

    private WeaponProjectiles() {
    }

    public record Entry(String weapon, WeaponProjectiles.Volley volley, float damageMultiplier, ItemFilter.Compiled filter) {
        Entry(String weapon, WeaponProjectiles.Volley volley, float damageMultiplier) {
            this(weapon, volley, damageMultiplier, ItemFilter.compile(List.of(weapon)));
        }

        static WeaponProjectiles.Entry parse(String entry) {
            int eq = entry.indexOf(61);
            if (eq <= 0) {
                return null;
            }

            String[] parts = entry.substring(eq + 1).split(",");
            if (parts.length > 2) {
                return null;
            }

            WeaponProjectiles.Volley volley = switch (parts[0].trim()) {
                case "gaels_greatsword" -> WeaponProjectiles.Volley.GAELS_GREATSWORD;
                case "devils_devastation" -> WeaponProjectiles.Volley.DEVILS_DEVASTATION;
                default -> null;
            };
            if (volley == null) {
                return null;
            }

            try {
                float multiplier = parts.length == 2 ? Float.parseFloat(parts[1].trim()) : 0.5F;
                return !(multiplier < 0.0F) && !(multiplier > 100.0F) ? new WeaponProjectiles.Entry(entry.substring(0, eq).trim(), volley, multiplier) : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    public enum Volley {
        GAELS_GREATSWORD,
        DEVILS_DEVASTATION;
    }
}

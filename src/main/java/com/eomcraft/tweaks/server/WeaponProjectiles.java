package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.compat.LethalityCompat;
import com.eomcraft.tweaks.util.ItemFilter;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public final class WeaponProjectiles {
    private static final int MIN_INTERVAL_TICKS = 5;
    private static final Map<ServerPlayer, Long> LAST_VOLLEY = new WeakHashMap<>();

    public static boolean isValid(Object o) {
        return o instanceof String s && WeaponProjectiles.Entry.parse(s) != null;
    }

    public static WeaponProjectiles.Entry find(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id != null && !id.toString().equals("lethality:gaels_greatsword") && !id.toString().equals("lethality:devils_devastation")) {
            for (String raw : ParryConfig.WEAPON_PROJECTILES.get()) {
                WeaponProjectiles.Entry entry = WeaponProjectiles.Entry.parse(raw);
                if (entry != null && ItemFilter.matches(entry.weapon, item)) {
                    return entry;
                }
            }

            return null;
        } else {
            return null;
        }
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

    public record Entry(String weapon, WeaponProjectiles.Volley volley, float damageMultiplier) {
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

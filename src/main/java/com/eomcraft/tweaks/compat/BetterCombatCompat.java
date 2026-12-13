package com.eomcraft.tweaks.compat;

import java.util.function.Consumer;
import net.bettercombat.api.MinecraftClient_BetterCombat;
import net.bettercombat.api.client.BetterCombatClientEvents;
import net.bettercombat.api.client.BetterCombatClientEvents.PlayerAttackHit;
import net.bettercombat.logic.WeaponRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

public final class BetterCombatCompat {
    private static final boolean LOADED = ModList.get().isLoaded("bettercombat");

    public static boolean cancelSwingIfAttacking() {
        return LOADED && BetterCombatCompat.Impl.cancelSwingIfAttacking();
    }

    public static boolean isBetterCombatWeapon(ItemStack stack) {
        return LOADED && BetterCombatCompat.Impl.isBetterCombatWeapon(stack);
    }

    public static void onAttackHit(Consumer<ItemStack> listener) {
        if (LOADED) {
            BetterCombatCompat.Impl.onAttackHit(listener);
        }
    }

    private BetterCombatCompat() {
    }

    private static final class Impl {
        static boolean isBetterCombatWeapon(ItemStack stack) {
            return WeaponRegistry.getAttributes(stack) != null;
        }

        static void onAttackHit(Consumer<ItemStack> listener) {
            BetterCombatClientEvents.ATTACK_HIT.register((PlayerAttackHit)(player, hand, targets, cursorTarget) -> {
                if (!hand.isOffHand()) {
                    listener.accept(hand.itemStack());
                }
            });
        }

        static boolean cancelSwingIfAttacking() {
            if (Minecraft.getInstance() instanceof MinecraftClient_BetterCombat client) {
                if (!client.isWeaponSwingInProgress()) {
                    return false;
                }

                client.cancelUpswing();
                return true;
            } else {
                return false;
            }
        }
    }
}

package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.compat.BetterCombatCompat;
import com.eomcraft.tweaks.compat.LethalityCompat;
import com.eomcraft.tweaks.network.C2SWeaponSlashPacket;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.server.WeaponProjectiles;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE, value = Dist.CLIENT)
public final class WeaponSlashClient {
    public static void register() {
        BetterCombatCompat.onAttackHit(weapon -> request(weapon.getItem()));
    }

    @SubscribeEvent
    public static void onLeftClickEmpty(LeftClickEmpty event) {
        swing(event.getEntity());
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide) {
            swing(event.getEntity());
        }
    }

    private static void swing(Player player) {
        if (player == Minecraft.getInstance().player) {
            ItemStack weapon = player.getMainHandItem();
            if (!BetterCombatCompat.isBetterCombatWeapon(weapon)) {
                request(weapon.getItem());
            }
        }
    }

    private static void request(Item item) {
        if (LethalityCompat.isLoaded() && WeaponProjectiles.find(item) != null) {
            ParryNetwork.sendToServer(new C2SWeaponSlashPacket());
        }
    }

    private WeaponSlashClient() {
    }
}

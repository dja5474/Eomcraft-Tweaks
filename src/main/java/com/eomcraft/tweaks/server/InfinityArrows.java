package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ModAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class InfinityArrows {
   public static final String FREE_TAG = "eomcraft_tweaks_infinite";
   private static final String FREE_TICK = "eomcraft_tweaks_free_ammo_tick";

   private InfinityArrows() {
   }

   public static ItemStack replaceAmmo(Player player, ItemStack weapon, ItemStack ammo) {
      if (weapon.getItem() instanceof ProjectileWeaponItem && !player.getAbilities().instabuild) {
         if (isFree(ammo)) {
            return null;
         } else {
            double chance = ModAttributes.value(player, ModAttributes.INFINITY_ARROW);
            if (chance <= 0.0D) {
               return null;
            } else {
               boolean free;
               if (ammo.isEmpty()) {
                  free = chance >= 1.0D;
               } else if (ammo.is(Items.ARROW)) {
                  free = chance >= 1.0D || player.level().isClientSide || player.getRandom().nextDouble() < chance;
               } else {
                  free = false;
               }

               if (!free) {
                  return null;
               } else {
                  if (!player.level().isClientSide) {
                     player.getPersistentData().putLong("eomcraft_tweaks_free_ammo_tick", player.level().getGameTime());
                  }

                  ItemStack copy = new ItemStack(Items.ARROW);
                  copy.getOrCreateTag().putBoolean("eomcraft_tweaks_infinite", true);
                  return copy;
               }
            }
         }
      } else {
         return null;
      }
   }

   public static boolean isFree(ItemStack stack) {
      return stack.getTag() != null && stack.getTag().getBoolean("eomcraft_tweaks_infinite");
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide() && !event.loadedFromDisk()) {
         Entity entity = event.getEntity();
         if (entity instanceof AbstractArrow) {
            AbstractArrow arrow = (AbstractArrow)entity;
            Entity owner = arrow.getOwner();
            if (owner instanceof Player) {
               Player player = (Player)owner;
               if (arrow.pickup == Pickup.ALLOWED) {
                  boolean firedNow = player.getPersistentData().getLong("eomcraft_tweaks_free_ammo_tick") == player.level().getGameTime();
                  boolean fromBow = player.getUseItem().getItem() instanceof ProjectileWeaponItem && !(player.getUseItem().getItem() instanceof CrossbowItem);
                  if (firedNow && fromBow) {
                     arrow.pickup = Pickup.CREATIVE_ONLY;
                  }
               }
            }
         }
      }

   }
}

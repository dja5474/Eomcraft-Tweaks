package com.eomcraft.tweaks.bossrush;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class ArenaBossInteract {
   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteract(PlayerInteractEvent.EntityInteract event) {
      if (blocked(event.getEntity(), event.getTarget())) {
         event.setCanceled(true);
         event.setCancellationResult(InteractionResult.FAIL);
      }

   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteractAt(PlayerInteractEvent.EntityInteractSpecific event) {
      if (blocked(event.getEntity(), event.getTarget())) {
         event.setCanceled(true);
         event.setCancellationResult(InteractionResult.FAIL);
      }

   }

   private static boolean blocked(Player player, Entity target) {
      if (player.level().dimension() != BossRush.ARENA) {
         return false;
      } else {
         ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
         return id != null && "cataclysm".equals(id.getNamespace());
      }
   }

   private ArenaBossInteract() {
   }
}

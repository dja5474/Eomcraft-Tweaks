package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.server.ProjectileThrough;
import com.finderfeed.fdbosses.config.BossConfig;
import com.finderfeed.fdbosses.content.data_components.ItemCoreDataComponent.CoreType;
import com.finderfeed.fdbosses.content.entities.chesed_boss.chesed_mini_ray.ChesedMiniRay;
import com.finderfeed.fdbosses.content.items.CoreItem;
import com.finderfeed.fdbosses.init.BossConfigs;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

public final class LightningCoreCompat {
   private static final String TAG = "eomcraft_tweaks_lightning_core";
   private static final UUID DAMAGE_ID = UUID.fromString("5c0b3f1e-7a2d-4e9b-9c41-00000000c0de");

   private LightningCoreCompat() {
   }

   public static void register() {
      if (ModList.get().isLoaded("fdbosses")) {
         MinecraftForge.EVENT_BUS.register(LightningCoreCompat.class);
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onArrowJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide() && !event.loadedFromDisk()) {
         Entity entity = event.getEntity();
         if (entity instanceof AbstractArrow) {
            AbstractArrow arrow = (AbstractArrow)entity;
            Entity owner = arrow.getOwner();
            if (owner instanceof Player) {
               Player player = (Player)owner;
               ItemStack weapon = weapon(player);
               if (!weapon.isEmpty() && CoreItem.getItemCore(weapon) == CoreType.LIGHTNING) {
                  arrow.getPersistentData().put("eomcraft_tweaks_lightning_core", weapon.save(new CompoundTag()));
               }

               return;
            }
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onArrowHit(LivingHurtEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide()) {
         Entity direct = ProjectileThrough.directEntity(event.getSource());
         if (direct instanceof AbstractArrow) {
            AbstractArrow arrow = (AbstractArrow)direct;
            if (arrow.getPersistentData().contains("eomcraft_tweaks_lightning_core")) {
               Entity owner = arrow.getOwner();
               if (owner instanceof Player) {
                  Player player = (Player)owner;
                  if (target != player) {
                     float chance = Mth.clamp(((BossConfig)BossConfigs.BOSS_CONFIG.get()).itemConfig.chanceToSummonLightningStrike / 100.0F, 0.0F, 1.0F);
                     if (target.getRandom().nextFloat() >= chance) {
                        return;
                     }

                     ItemStack bow = ItemStack.of(arrow.getPersistentData().getCompound("eomcraft_tweaks_lightning_core"));
                     if (bow.isEmpty()) {
                        return;
                     }

                     AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
                     double base = attack == null ? 0.0D : attack.getBaseValue();
                     bow.addAttributeModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, "eomcraft_tweaks lightning core", (double)event.getAmount() - base, Operation.ADDITION), EquipmentSlot.MAINHAND);
                     ChesedMiniRay.summon(target.level(), target, bow, player);
                     return;
                  }
               }
            }

            return;
         }
      }

   }

   private static ItemStack weapon(Player player) {
      if (player.getUseItem().getItem() instanceof ProjectileWeaponItem) {
         return player.getUseItem();
      } else if (player.getMainHandItem().getItem() instanceof ProjectileWeaponItem) {
         return player.getMainHandItem();
      } else {
         return player.getOffhandItem().getItem() instanceof ProjectileWeaponItem ? player.getOffhandItem() : ItemStack.EMPTY;
      }
   }
}

package com.eomcraft.tweaks.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class BowDamage {
   private static final ResourceLocation DAMAGE_ATTR = new ResourceLocation("ranged_weapon", "damage");
   private static final ResourceLocation VELOCITY_ATTR = new ResourceLocation("ranged_weapon", "velocity");
   public static final ResourceLocation CRIT_CHANCE_ATTR = new ResourceLocation("brutality", "critical_strike_chance");
   public static final ResourceLocation CRIT_DAMAGE_ATTR = new ResourceLocation("brutality", "critical_strike_damage");
   private static final double BASE_SPEED = 3.0D;
   private static final double CRIT_MIN_CHARGE = 0.9D;
   private static final String TAG = "eomcraft_tweaks_bow_damage";

   private BowDamage() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide() && !event.loadedFromDisk()) {
         Entity entity = event.getEntity();
         if (entity instanceof Projectile) {
            Projectile projectile = (Projectile)entity;
            Entity owner = projectile.getOwner();
            if (owner instanceof Player) {
               Player player = (Player)owner;
               ItemStack bow = player.getUseItem();
               if (!bow.isEmpty() && bow.getItem() instanceof ProjectileWeaponItem && !(bow.getItem() instanceof CrossbowItem)) {
                  double damage = attribute(player, DAMAGE_ATTR, 0.0D);
                  if (damage <= 0.0D) {
                     return;
                  }

                  int power = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, bow);
                  if (power > 0) {
                     damage *= 1.0D + 0.25D * (double)(power + 1);
                  }

                  double fullSpeed = Math.max(0.1D, 3.0D + attribute(player, VELOCITY_ATTR, 0.0D));
                  double speed = Math.min(projectile.getDeltaMovement().length(), fullSpeed);
                  CompoundTag tag = new CompoundTag();
                  tag.putDouble("damage", damage * speed / 3.0D);
                  tag.putBoolean("canCrit", speed >= fullSpeed * 0.9D);
                  tag.putDouble("critChance", attribute(player, CRIT_CHANCE_ATTR, 1.0D) - 1.0D);
                  tag.putDouble("critDamage", attribute(player, CRIT_DAMAGE_ATTR, 1.0D));
                  projectile.getPersistentData().put("eomcraft_tweaks_bow_damage", tag);
                  if (projectile instanceof AbstractArrow) {
                     AbstractArrow arrow = (AbstractArrow)projectile;
                     arrow.setCritArrow(false);
                  }

                  return;
               }

               return;
            }
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onHurt(LivingHurtEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide) {
         Entity direct = ProjectileThrough.directEntity(event.getSource());
         if (direct != null && direct.getPersistentData().contains("eomcraft_tweaks_bow_damage")) {
            CompoundTag tag = direct.getPersistentData().getCompound("eomcraft_tweaks_bow_damage");
            double amount = tag.getDouble("damage");
            if (tag.getBoolean("canCrit") && target.getRandom().nextDouble() < tag.getDouble("critChance")) {
               amount *= tag.getDouble("critDamage");
               showCrit(target);
            }

            event.setAmount((float)Math.max(0.0D, amount));
         }
      }

   }

   private static void showCrit(LivingEntity target) {
      Level var2 = target.level();
      if (var2 instanceof ServerLevel level) {
         level.getChunkSource().broadcastAndSend(target, new ClientboundAnimatePacket(target, 4));
         level.playSound((Player)null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.0F);
      }

   }

   static double attribute(LivingEntity entity, ResourceLocation id, double fallback) {
      Attribute attribute = (Attribute)ForgeRegistries.ATTRIBUTES.getValue(id);
      if (attribute == null) {
         return fallback;
      } else {
         AttributeInstance instance = entity.getAttribute(attribute);
         return instance == null ? fallback : instance.getValue();
      }
   }
}

package com.eomcraft.tweaks.level;

import com.eomcraft.tweaks.bossrush.BossRush;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.S2CMobLevelPacket;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class MobLevels {
   private static final String TAG = "eomcraft_tweaks_level";
   private static final UUID HEALTH_ID = UUID.fromString("3b6f9a8e-5d2c-4c1e-9f3a-7e1d2b4c6a01");
   private static final UUID DAMAGE_ID = UUID.fromString("3b6f9a8e-5d2c-4c1e-9f3a-7e1d2b4c6a02");

   public static int getLevel(LivingEntity entity) {
      return Math.max(1, entity.getPersistentData().getInt("eomcraft_tweaks_level"));
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      Level mobLevel_ = event.getLevel();
      if (mobLevel_ instanceof ServerLevel level) {
         Entity var6 = event.getEntity();
         if (var6 instanceof Mob mob) {
            if (mob.getPersistentData().contains("eomcraft_tweaks_level")) {
               return;
            }

            int mobLevel = LevelConfig.fixedLevel(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()));
            if (mobLevel < 1) {
               if (!LevelConfig.SCALE_MOBS.get() || !(mob instanceof Enemy)) {
                  return;
               }

               if (level.getServer().getPlayerList().getPlayerCount() == 0) {
                  return;
               }

               int top = PlayerLevels.highestOnlineLevel(level.getServer());
               int variance = LevelConfig.MOB_LEVEL_VARIANCE.get();
               mobLevel = Math.max(1, top - (variance > 0 ? mob.getRandom().nextInt(variance + 1) : 0));
            }

            mobLevel = Math.min(mobLevel, LevelConfig.MAX_LEVEL.get());
            mob.getPersistentData().putInt("eomcraft_tweaks_level", mobLevel);
            applyScaling(mob, mobLevel);
            return;
         }
      }

   }

   public static void assignLevel(Mob mob, int mobLevel) {
      if (!mob.getPersistentData().contains("eomcraft_tweaks_level")) {
         mobLevel = Math.max(1, Math.min(mobLevel, LevelConfig.MAX_LEVEL.get()));
         mob.getPersistentData().putInt("eomcraft_tweaks_level", mobLevel);
         applyScaling(mob, mobLevel);
      }
   }

   private static void applyScaling(Mob mob, int mobLevel) {
      AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
      double healthBonus = LevelConfig.MOB_HEALTH.at(mobLevel);
      if (health != null && healthBonus > 0.0D && health.getModifier(HEALTH_ID) == null) {
         health.addPermanentModifier(new AttributeModifier(HEALTH_ID, "Mob level health", healthBonus, Operation.ADDITION));
         mob.setHealth(mob.getMaxHealth());
      }

      AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
      double damageBonus = LevelConfig.MOB_DAMAGE.at(mobLevel);
      if (damage != null && damageBonus > 0.0D && damage.getModifier(DAMAGE_ID) == null) {
         damage.addPermanentModifier(new AttributeModifier(DAMAGE_ID, "Mob level damage", damageBonus, Operation.ADDITION));
      }

   }

   @SubscribeEvent
   public static void onHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         Entity direct = event.getSource().getEntity();
         if (direct instanceof Mob) {
            Mob mob = (Mob)direct;
            if (mob.getPersistentData().contains("eomcraft_tweaks_level")) {
               direct = event.getSource().getDirectEntity();
               if (direct != null && direct != mob) {
                  double bonus = LevelConfig.MOB_DAMAGE.at(getLevel(mob)) * LevelConfig.MOB_RANGED_DAMAGE_SCALE.get();
                  if (bonus > 0.0D) {
                     event.setAmount((float)((double)event.getAmount() + bonus));
                  }

                  return;
               }

               return;
            }
         }

      }
   }

   @SubscribeEvent
   public static void onStartTracking(PlayerEvent.StartTracking event) {
      Entity player_ = event.getTarget();
      if (player_ instanceof Mob mob) {
         if (mob instanceof Enemy || mob.getPersistentData().contains("eomcraft_tweaks_level")) {
            Player level = event.getEntity();
            if (level instanceof ServerPlayer) {
               ServerPlayer player = (ServerPlayer)level;
               int var5 = mob.getPersistentData().getInt("eomcraft_tweaks_level");
               ParryNetwork.sendTo(player, new S2CMobLevelPacket(mob.getId(), var5));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (!victim.level().isClientSide && victim instanceof Enemy) {
         Entity health_ = event.getSource().getEntity();
         if (health_ instanceof ServerPlayer) {
            ServerPlayer killer = (ServerPlayer)health_;
            if (!killer.isSpectator()) {
               if (victim.level().dimension() == BossRush.ARENA) {
                  return;
               }

               AttributeInstance health = victim.getAttribute(Attributes.MAX_HEALTH);
               double baseHealth = health != null ? health.getBaseValue() : (double)victim.getMaxHealth();
               double xp = baseHealth * LevelConfig.XP_PER_MOB_HEALTH.get() * (1.0D + LevelConfig.XP_BONUS_PER_MOB_LEVEL.get() * (double)(getLevel(victim) - 1));
               PlayerLevels.addXp(killer, (int)Math.max(1L, Math.round(xp)));
               return;
            }
         }

      }
   }

   private MobLevels() {
   }
}

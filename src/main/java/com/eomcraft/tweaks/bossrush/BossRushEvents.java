package com.eomcraft.tweaks.bossrush;

import com.eomcraft.tweaks.level.MobLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "eomcraft_tweaks"
)
public final class BossRushEvents {
   private static final ResourceLocation OBSIDILITH = new ResourceLocation("bosses_of_mass_destruction", "obsidilith");

   @SubscribeEvent
   public static void onServerTick(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END) {
         BossRushManager.tick(event.getServer());
      }

   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      BossRushManager.clearAll();
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onJoin(EntityJoinLevelEvent event) {
      Level entity_ = event.getLevel();
      if (entity_ instanceof ServerLevel level) {
         if (BossRushManager.isArena(level)) {
            Entity entity = event.getEntity();
            if (entity instanceof Player) {
               return;
            }

            if (!(entity instanceof EnderDragon) && !event.loadedFromDisk()) {
               BossRushSession session = BossRushManager.bySlot(BossRush.slotOf(entity.getX()));
               boolean running = session != null && (session.state == BossRushState.FIGHTING || BossRushManager.spawning);
               if (entity instanceof Mob) {
                  Mob mob = (Mob)entity;
                  if (!running) {
                     event.setCanceled(true);
                     return;
                  }

                  mob.getPersistentData().putUUID("eomcraft_tweaks_bossrush", session.id);
                  mob.setPersistenceRequired();
                  BossOrder.Boss boss = session.currentBoss();
                  if (boss != null && boss.rushLevel() && boss.matches(mob.getType())) {
                     MobLevels.assignLevel(mob, boss.level());
                  }
               } else if (entity instanceof ItemEntity) {
                  ItemEntity item = (ItemEntity)entity;
                  if (!(item.getOwner() instanceof Player)) {
                     event.setCanceled(true);
                  }
               } else if (entity instanceof ExperienceOrb) {
                  event.setCanceled(true);
               }

               return;
            }

            event.setCanceled(true);
            return;
         }
      }

   }

   private static boolean fromSession(Entity entity) {
      return entity.getPersistentData().hasUUID("eomcraft_tweaks_bossrush");
   }

   @SubscribeEvent
   public static void onDrops(LivingDropsEvent event) {
      if (fromSession(event.getEntity())) {
         event.setCanceled(true);
      }

   }

   @SubscribeEvent
   public static void onExperience(LivingExperienceDropEvent event) {
      if (fromSession(event.getEntity())) {
         event.setDroppedExperience(0);
      }

   }

   @SubscribeEvent
   public static void onExplosion(ExplosionEvent.Detonate event) {
      if (BossRushManager.isArena(event.getLevel())) {
         event.getAffectedBlocks().clear();
      }

   }

   @SubscribeEvent
   public static void onGriefing(EntityMobGriefingEvent event) {
      if (event.getEntity() != null && BossRushManager.isArena(event.getEntity().level())) {
         event.setResult(Result.DENY);
      }

   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onUseTombstone(PlayerInteractEvent.RightClickBlock event) {
      Level pos_ = event.getLevel();
      if (pos_ instanceof ServerLevel level) {
         if (BossRushManager.isArena(level)) {
            BlockPos pos = event.getPos();
            int slot = BossRush.slotOf(pos);
            if (pos.equals(BossRush.tombstone(slot)) && BossRushSession.isTombstone(level.getBlockState(pos))) {
               event.setCanceled(true);
               event.setCancellationResult(InteractionResult.SUCCESS);
               if (event.getHand() == InteractionHand.MAIN_HAND) {
                  Player session_ = event.getEntity();
                  if (session_ instanceof ServerPlayer) {
                     ServerPlayer player = (ServerPlayer)session_;
                     BossRushSession session = BossRushManager.get(player);
                     if (session != null && session.slot == slot) {
                        BossRushManager.startNow(player);
                     }

                     return;
                  }
               }

               return;
            }

            return;
         }
      }

   }

   @SubscribeEvent
   public static void onBreak(BlockEvent.BreakEvent event) {
      LevelAccessor var2 = event.getLevel();
      if (var2 instanceof ServerLevel level) {
         if (BossRushManager.isArena(level) && !event.getPlayer().isCreative() && !ArenaGuard.playerMayBreak(event.getPos(), event.getState())) {
            event.setCanceled(true);
         }
      }

   }

   @SubscribeEvent
   public static void onObsidilithDeath(LivingDeathEvent event) {
      Level var2 = event.getEntity().level();
      if (var2 instanceof ServerLevel level) {
         if (BossRushManager.isArena(level)) {
            if (!OBSIDILITH.equals(ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType()))) {
               return;
            }

            ArenaGuard.clearObsidilithBlocks(level, BossRush.slotOf(event.getEntity().getX()));
            return;
         }
      }

   }

   @SubscribeEvent
   public static void onPlace(BlockEvent.EntityPlaceEvent event) {
      LevelAccessor var3 = event.getLevel();
      if (var3 instanceof ServerLevel level) {
         if (BossRushManager.isArena(level)) {
            Entity var4 = event.getEntity();
            if (var4 instanceof Player) {
               Player player = (Player)var4;
               if (!player.isCreative()) {
                  event.setCanceled(true);
               }
            }
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPlayerDeath(LivingDeathEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (BossRushManager.get(player) != null) {
            if (!BossRushManager.isArena(player.level())) {
               return;
            }

            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            player.clearFire();
            player.getFoodData().setFoodLevel(Math.max(player.getFoodData().getFoodLevel(), 6));
            BossRushManager.abort(player, Component.translatable("message.eomcraft_tweaks.bossrush.died"));
            return;
         }
      }

   }

   @SubscribeEvent
   public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         BossRushManager.logout(player);
      }

   }

   @SubscribeEvent
   public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (BossRushManager.isArena(player.level()) && BossRushManager.get(player) == null) {
            BossRushManager.sendBack(player);
         }
      }

   }

   @SubscribeEvent
   public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (event.getTo() == BossRush.ARENA) {
            if (BossRushManager.get(player) == null && !player.isCreative() && !player.isSpectator()) {
               player.server.execute(() -> BossRushManager.sendBack(player));
            }

            return;
         }
      }

   }

   private BossRushEvents() {
   }
}

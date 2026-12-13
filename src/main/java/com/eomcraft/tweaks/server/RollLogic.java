package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.compat.HitIndicatorCompat;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.RollPackets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent.ImpactResult;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class RollLogic {
   private static final String TAG = "eomcraft_tweaks_roll";
   private static final String INVULNERABLE_END = "invulnerableEnd";
   private static final String COOLDOWN_END = "cooldownEnd";
   private static final String COOLDOWN_TOTAL = "cooldownTotal";

   public static void tryRoll(ServerPlayer player, RollPackets.Direction direction, boolean animate) {
      if (!player.isSpectator() && player.isAlive() && !player.isSleeping() && !player.isPassenger()) {
         long now = player.level().getGameTime();
         CompoundTag data = data(player);
         if (now < data.getLong("cooldownEnd") - 2L) {
            sync(player, data, now);
         } else {
            int cooldown = ParryConfig.ROLL_COOLDOWN_TICKS.get();
            data.putLong("invulnerableEnd", now + (long)((Integer)ParryConfig.ROLL_INVULNERABLE_TICKS.get()).intValue());
            data.putLong("cooldownEnd", now + (long)cooldown);
            data.putInt("cooldownTotal", cooldown);
            sync(player, data, now);
            if (animate) {
               ParryNetwork.sendToTrackers(player, new RollPackets.RollAnim(player.getId(), direction));
            }

            player.level().playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5F, 0.6F);
         }
      }
   }

   public static boolean isInvulnerable(ServerPlayer player) {
      return player.level().getGameTime() < data(player).getLong("invulnerableEnd");
   }

   private static void onDodged(ServerPlayer player) {
      long now = player.level().getGameTime();
      CompoundTag data = data(player);
      long shortened = now + (long)((Integer)ParryConfig.ROLL_DODGE_COOLDOWN_TICKS.get()).intValue();
      if (shortened < data.getLong("cooldownEnd")) {
         data.putLong("cooldownEnd", shortened);
         sync(player, data, now);
      }

   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(LivingAttackEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (isInvulnerable(player) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !HitIndicatorCompat.undodgeable(player)) {
            event.setCanceled(true);
            if (event.getSource().getEntity() != null || event.getSource().getDirectEntity() != null) {
               onDodged(player);
            }
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onProjectileImpact(ProjectileImpactEvent event) {
      if (!event.getProjectile().level().isClientSide) {
         HitResult var3 = event.getRayTraceResult();
         if (var3 instanceof EntityHitResult) {
            EntityHitResult hit = (EntityHitResult)var3;
            Entity var4 = hit.getEntity();
            if (var4 instanceof ServerPlayer) {
               ServerPlayer player = (ServerPlayer)var4;
               if (isInvulnerable(player) && event.getProjectile().getOwner() != player) {
                  event.setImpactResult(ImpactResult.SKIP_ENTITY);
                  onDodged(player);
               }
            }
         }

      }
   }

   private static void sync(ServerPlayer player, CompoundTag data, long now) {
      int remaining = (int)Math.max(0L, data.getLong("cooldownEnd") - now);
      int total = Math.max(1, data.getInt("cooldownTotal"));
      ParryNetwork.sendTo(player, new RollPackets.Cooldown(Math.min(remaining, total), total));
   }

   @SubscribeEvent
   public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
      Player data_ = event.getEntity();
      if (data_ instanceof ServerPlayer player) {
         CompoundTag data = data(player);
         data.putLong("invulnerableEnd", 0L);
         data.putLong("cooldownEnd", 0L);
         sync(player, data, player.level().getGameTime());
      }

   }

   private static CompoundTag data(ServerPlayer player) {
      CompoundTag root = player.getPersistentData();
      if (!root.contains("eomcraft_tweaks_roll")) {
         root.put("eomcraft_tweaks_roll", new CompoundTag());
      }

      return root.getCompound("eomcraft_tweaks_roll");
   }

   private RollLogic() {
   }
}

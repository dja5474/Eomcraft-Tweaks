package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.ParryParticles;
import com.eomcraft.tweaks.ParrySounds;
import com.eomcraft.tweaks.compat.HitIndicatorCompat;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.S2CCooldownPacket;
import com.eomcraft.tweaks.network.S2CParryAnimPacket;
import com.eomcraft.tweaks.network.S2CParrySuccessPacket;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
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
public final class ParryLogic {
   private static final String TAG = "eomcraft_tweaks";
   private static final String WINDOW_END = "windowEnd";
   private static final String COOLDOWN_END = "cooldownEnd";
   private static final String COOLDOWN_TOTAL = "cooldownTotal";
   private static final String WINDOW_TOTAL = "windowTotal";
   private static final String LAST_MOTION = "lastMotion";
   private static final String CHAINING = "chaining";

   public static void tryStartParry(ServerPlayer player, S2CParryAnimPacket.Motion motion) {
      if (!player.isSpectator() && player.isAlive() && !player.isSleeping()) {
         long now = player.level().getGameTime();
         CompoundTag data = data(player);
         if (now < data.getLong("cooldownEnd")) {
            sync(player, data, now);
         } else {
            openWindow(player, data, now, ParryConfig.PARRY_WINDOW_TICKS.get(), ParryConfig.COOLDOWN_TICKS.get());
            data.putInt("lastMotion", motion.ordinal());
            data.putBoolean("chaining", false);
            ParryNetwork.sendToTrackers(player, new S2CParryAnimPacket(player.getId(), motion, 1.0F));
            player.level().playSound((Player)null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ParrySounds.PARRY_READY.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onAttack(LivingAttackEvent event) {
      LivingEntity source = event.getEntity();
      if (source instanceof ServerPlayer player) {
         DamageSource var11 = event.getSource();
         CompoundTag data = data(player);
         long now = player.level().getGameTime();
         if (now < data.getLong("windowEnd")) {
            if (!var11.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
               if (!HitIndicatorCompat.unparryable(player)) {
                  ParryLogic.Result result = check(player, var11);
                  if (result != ParryLogic.Result.BEHIND) {
                     event.setCanceled(true);
                     if (result == ParryLogic.Result.PARRY) {
                        Entity direct = var11.getDirectEntity();
                        Entity attacker = var11.getEntity();
                        if (direct instanceof Projectile) {
                           Projectile projectile = (Projectile)direct;
                           deflect(projectile, player);
                           onParried(player, data, now, var11.getSourcePosition(), (LivingEntity)null);
                        } else {
                           Vec3 var10003 = var11.getSourcePosition();
                           LivingEntity var10004;
                           if (attacker instanceof LivingEntity) {
                              LivingEntity l = (LivingEntity)attacker;
                              var10004 = l;
                           } else {
                              var10004 = null;
                           }

                           onParried(player, data, now, var10003, var10004);
                        }

                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onProjectileImpact(ProjectileImpactEvent event) {
      Projectile projectile = event.getProjectile();
      if (!projectile.level().isClientSide && ParryConfig.DEFLECT_PROJECTILES.get()) {
         if (event.getImpactResult() == ImpactResult.DEFAULT) {
            HitResult player_ = event.getRayTraceResult();
            if (player_ instanceof EntityHitResult) {
               EntityHitResult hit = (EntityHitResult)player_;
               Entity data_ = hit.getEntity();
               if (data_ instanceof ServerPlayer) {
                  ServerPlayer player = (ServerPlayer)data_;
                  if (projectile.getOwner() != player) {
                     CompoundTag data = data(player);
                     long now = player.level().getGameTime();
                     if (now < data.getLong("windowEnd") && !player.isSpectator()) {
                        Vec3 from = projectile.position();
                        if (!inFront(player, from)) {
                           return;
                        }

                        event.setImpactResult(ImpactResult.SKIP_ENTITY);
                        deflect(projectile, player);
                        onParried(player, data, now, from, (LivingEntity)null);
                        return;
                     }

                     return;
                  }
               }

            }
         }
      }
   }

   private static void onParried(ServerPlayer player, CompoundTag data, long now, Vec3 from, LivingEntity meleeAttacker) {
      if (data.getBoolean("chaining")) {
         S2CParryAnimPacket.Motion[] motions = S2CParryAnimPacket.Motion.values();
         S2CParryAnimPacket.Motion next = motions[Math.floorMod(data.getInt("lastMotion"), motions.length)].next();
         data.putInt("lastMotion", next.ordinal());
         ParryNetwork.sendToTrackersAndSelf(player, new S2CParryAnimPacket(player.getId(), next, ((Double)ParryConfig.CHAIN_MOTION_SPEED.get()).floatValue()));
      }

      data.putBoolean("chaining", true);
      openWindow(player, data, now, ParryConfig.CHAIN_PARRY_TICKS.get(), ParryConfig.SUCCESS_COOLDOWN_TICKS.get());
      if (meleeAttacker != null && meleeAttacker != player) {
         double kb = ParryConfig.KNOCKBACK.get();
         if (kb > 0.0D) {
            meleeAttacker.knockback(kb, player.getX() - meleeAttacker.getX(), player.getZ() - meleeAttacker.getZ());
         }

         int stun = ParryConfig.STUN_TICKS.get();
         if (stun > 0) {
            meleeAttacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, stun, 3, false, false));
            meleeAttacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, stun, 1, false, false));
         }
      }

      playParryEffects(player, from);
   }

   private static void deflect(Projectile projectile, ServerPlayer player) {
      Vec3 vel = projectile.getDeltaMovement();
      double speed = Math.max(vel.length(), 0.8D);
      Entity shooter = projectile.getOwner();
      Vec3 dir;
      if (shooter != null && shooter.isAlive() && shooter != player && shooter.level() == player.level()) {
         dir = (new Vec3(shooter.getX(), shooter.getY(0.6D), shooter.getZ())).subtract(projectile.position()).normalize();
      } else {
         dir = player.getLookAngle();
      }

      projectile.setOwner(player);
      if (projectile instanceof AbstractHurtingProjectile fireball) {
         fireball.xPower = dir.x * 0.1D;
         fireball.yPower = dir.y * 0.1D;
         fireball.zPower = dir.z * 0.1D;
      }

      projectile.setDeltaMovement(dir.scale(speed));
      float yRot = (float)(Mth.atan2(dir.x, dir.z) * 57.2957763671875D);
      float xRot = (float)(Mth.atan2(dir.y, dir.horizontalDistance()) * 57.2957763671875D);
      projectile.setYRot(yRot);
      projectile.setXRot(xRot);
      projectile.yRotO = yRot;
      projectile.xRotO = xRot;
      projectile.setPos(projectile.position().add(dir.scale(0.6D)));
      projectile.hasImpulse = true;
      projectile.hurtMarked = true;
   }

   private static ParryLogic.Result check(ServerPlayer player, DamageSource source) {
      if (source.is(DamageTypeTags.IS_FALL)) {
         return ParryLogic.Result.PARRY;
      } else {
         Entity direct = source.getDirectEntity();
         if (direct instanceof Projectile) {
            if (!ParryConfig.DEFLECT_PROJECTILES.get()) {
               return ParryLogic.Result.BLOCK;
            }
         } else {
            if (source.is(DamageTypeTags.IS_EXPLOSION)) {
               Vec3 from = source.getSourcePosition();
               return from != null && !inFront(player, from) ? ParryLogic.Result.BEHIND : ParryLogic.Result.PARRY;
            }

            if (source.is(DamageTypeTags.IS_FIRE)) {
               return ParryLogic.Result.BLOCK;
            }

            if (direct == null && source.getEntity() == null) {
               return ParryLogic.Result.BLOCK;
            }
         }

         Vec3 from = source.getSourcePosition();
         if (from == null) {
            return ParryLogic.Result.BLOCK;
         } else {
            return inFront(player, from) ? ParryLogic.Result.PARRY : ParryLogic.Result.BEHIND;
         }
      }
   }

   private static boolean inFront(ServerPlayer player, Vec3 from) {
      Vec3 toSource = new Vec3(from.x - player.getX(), 0.0D, from.z - player.getZ());
      if (toSource.lengthSqr() < 1.0E-4D) {
         return true;
      } else {
         Vec3 look = player.getViewVector(1.0F);
         look = new Vec3(look.x, 0.0D, look.z);
         if (look.lengthSqr() < 1.0E-4D) {
            return true;
         } else {
            double cos = toSource.normalize().dot(look.normalize());
            double halfAngle = Math.toRadians(ParryConfig.PARRY_ANGLE.get() / 2.0D);
            return cos >= Math.cos(halfAngle);
         }
      }
   }

   private static void playParryEffects(ServerPlayer player, Vec3 from) {
      ServerLevel level = player.serverLevel();
      Vec3 dir = from != null ? new Vec3(from.x - player.getX(), 0.0D, from.z - player.getZ()) : Vec3.ZERO;
      if (dir.lengthSqr() < 1.0E-4D) {
         Vec3 look = player.getViewVector(1.0F);
         dir = new Vec3(look.x, 0.0D, look.z);
      }

      dir = dir.lengthSqr() < 1.0E-4D ? Vec3.ZERO : dir.normalize();
      double chestY = player.getY() + (double)player.getBbHeight() * 0.72D;
      Vec3 p = (new Vec3(player.getX(), chestY, player.getZ())).add(dir.scale(0.7D));
      if (ParryConfig.PARRY_SOUND.get()) {
         level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ParrySounds.PARRY_SUCCESS.get(), SoundSource.PLAYERS, ((Double)ParryConfig.PARRY_SOUND_VOLUME.get()).floatValue(), 1.0F);
      }

      level.sendParticles((SimpleParticleType)ParryParticles.FLASH_MAIN.get(), p.x, p.y, p.z, 0, 1.0D, 0.0D, 0.0D, 1.0D);
      level.sendParticles((SimpleParticleType)ParryParticles.SPARK.get(), p.x, p.y, p.z, 26, 0.08D, 0.08D, 0.08D, 0.42D);
      level.sendParticles((SimpleParticleType)ParryParticles.SPARK.get(), p.x, p.y, p.z, 12, 0.2D, 0.2D, 0.2D, 0.18D);
      ParryNetwork.sendTo(player, new S2CParrySuccessPacket());
   }

   private static void openWindow(ServerPlayer player, CompoundTag data, long now, int window, int cooldown) {
      long windowEnd = now + (long)window;
      data.putLong("windowEnd", windowEnd);
      data.putInt("windowTotal", window);
      data.putLong("cooldownEnd", windowEnd + (long)cooldown);
      data.putInt("cooldownTotal", cooldown);
      sync(player, data, now);
   }

   private static void sync(ServerPlayer player, CompoundTag data, long now) {
      long windowEnd = data.getLong("windowEnd");
      long cooldownEnd = data.getLong("cooldownEnd");
      int window = (int)Math.max(0L, windowEnd - now);
      int cooldown = (int)Math.max(0L, cooldownEnd - Math.max(now, windowEnd));
      int total = Math.max(1, data.getInt("cooldownTotal"));
      ParryNetwork.sendTo(player, new S2CCooldownPacket(window, Math.max(1, data.getInt("windowTotal")), total, Mth.clamp(cooldown, 0, total), ParryConfig.COOLDOWN_TICKS.get()));
   }

   @SubscribeEvent
   public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
      Player data_ = event.getEntity();
      if (data_ instanceof ServerPlayer player) {
         CompoundTag data = data(player);
         data.putLong("windowEnd", 0L);
         data.putLong("cooldownEnd", 0L);
         data.putInt("cooldownTotal", 1);
         sync(player, data, player.level().getGameTime());
      }

   }

   private static CompoundTag data(ServerPlayer player) {
      CompoundTag root = player.getPersistentData();
      if (!root.contains("eomcraft_tweaks")) {
         root.put("eomcraft_tweaks", new CompoundTag());
      }

      return root.getCompound("eomcraft_tweaks");
   }

   private ParryLogic() {
   }

   private static enum Result {
      PARRY,
      BEHIND,
      BLOCK;
   }
}

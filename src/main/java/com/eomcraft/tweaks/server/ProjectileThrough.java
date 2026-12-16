package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class ProjectileThrough {
   public static final ResourceKey<DamageType> PIERCING_SHOT = ResourceKey.create(Registries.DAMAGE_TYPE, EomcraftTweaks.id("piercing_shot"));
   private static final ThreadLocal<Entity> PROJECTILE = new ThreadLocal();
   private static final ThreadLocal<Entity> WATCH = new ThreadLocal();
   private static final ThreadLocal<Boolean> LANDED = ThreadLocal.withInitial(() -> false);

   public static Entity directEntity(DamageSource source) {
      if (source.is(PIERCING_SHOT)) {
         Entity projectile = (Entity)PROJECTILE.get();
         if (projectile != null) {
            return projectile;
         }
      }

      return source.getDirectEntity();
   }

   public static boolean hurt(Entity target, DamageSource source, float amount, Projectile projectile) {
      amount = GunDamage.hitDamage(projectile, amount);
      boolean var10000;
      label88: {
         if (target instanceof LivingEntity living) {
            if (living.invulnerableTime > 10) {
               var10000 = true;
               break label88;
            }
         }

         var10000 = false;
      }

      boolean recentlyHurt = var10000;
      if (target instanceof EnderMan && shouldRetry(target, source, projectile)) {
         return piercing(target, amount, projectile);
      } else {
         Entity outerWatch = (Entity)WATCH.get();
         boolean outerLanded = LANDED.get();
         WATCH.set(target);
         LANDED.set(false);

         boolean hit;
         boolean landed;
         try {
            hit = target.hurt(source, amount);
            landed = LANDED.get();
         } finally {
            WATCH.set(outerWatch);
            LANDED.set(outerLanded);
         }

         if (!landed && !recentlyHurt && shouldRetry(target, source, projectile)) {
            return piercing(target, amount, projectile) || hit;
         } else {
            return hit;
         }
      }
   }

   private static boolean piercing(Entity target, float amount, Projectile projectile) {
      DamageSource piercing = new DamageSource(target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PIERCING_SHOT), (Entity)null, projectile.getOwner());
      PROJECTILE.set(projectile);

      boolean var4;
      try {
         var4 = target.hurt(piercing, amount);
      } finally {
         PROJECTILE.remove();
      }

      return var4;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onHurt(LivingHurtEvent event) {
      if (event.getEntity() == WATCH.get()) {
         LANDED.set(true);
      }

   }

   private static boolean shouldRetry(Entity target, DamageSource source, Projectile projectile) {
      if (!target.level().isClientSide && ParryConfig.PROJECTILES_ALWAYS_HIT.get()) {
         if (target instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)target;
            if (!(target instanceof Player) && living.isAlive()) {
               if (!(target instanceof Enemy) && !target.getType().is(BossDebuffs.BOSSES)) {
                  return false;
               }

               return projectile.getOwner() instanceof Player && source.is(DamageTypeTags.IS_PROJECTILE);
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private ProjectileThrough() {
   }
}

package com.eomcraft.tweaks.server;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.util.BaseLock;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.slf4j.Logger;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE
)
public final class RegisteredHealth {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static Map<EntityType<? extends LivingEntity>, AttributeSupplier.Builder> modifications;
   private static Set<EntityType<?>> forced;

   public static void onAttributeModification(EntityAttributeModificationEvent event) {
      try {
         Field field = EntityAttributeModificationEvent.class.getDeclaredField("entityAttributes");
         field.setAccessible(true);
         modifications = (Map)field.get(event);
      } catch (RuntimeException | ReflectiveOperationException var2) {
         LOGGER.warn("Registered max health: can't read the attribute modifications, feature off", var2);
      }

   }

   private static Set<EntityType<?>> forced() {
      if (forced == null) {
         Set<EntityType<?>> types = new HashSet();
         if (modifications != null) {
            modifications.forEach((type, builder) -> {
               if (type != EntityType.PLAYER && builder.hasAttribute(Attributes.MAX_HEALTH)) {
                  types.add(type);
               }

            });
         }

         forced = types;
         modifications = null;
         LOGGER.info("Registered max health: locked for {} entity types", types.size());
      }

      return forced;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onJoin(EntityJoinLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel) {
         Entity health_ = event.getEntity();
         if (health_ instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)health_;
            if (!(living instanceof Player) && ParryConfig.REGISTERED_MAX_HEALTH.get()) {
               if (!forced().contains(living.getType())) {
                  return;
               }

               AttributeInstance health = living.getAttribute(Attributes.MAX_HEALTH);
               if (health == null) {
                  return;
               }

               double base = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>)living.getType()).getBaseValue(Attributes.MAX_HEALTH);
               float oldMax = living.getMaxHealth();
               float hp = living.getHealth();
               ((BaseLock)health).eomcraft$lockBase(base);
               health.setBaseValue(base);
               float newMax = living.getMaxHealth();
               if (newMax != oldMax && oldMax > 0.0F && hp > 0.0F) {
                  living.setHealth(hp / oldMax * newMax);
               }

               return;
            }

            return;
         }
      }

   }

   private RegisteredHealth() {
   }
}

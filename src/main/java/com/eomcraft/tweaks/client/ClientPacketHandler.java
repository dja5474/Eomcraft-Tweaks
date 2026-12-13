package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.network.S2CCooldownPacket;
import com.eomcraft.tweaks.network.S2CParryAnimPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

public final class ClientPacketHandler {
   public static void playAnimation(int entityId, S2CParryAnimPacket.Motion motion, float speed) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Entity entity = mc.level.getEntity(entityId);
         if (entity instanceof AbstractClientPlayer) {
            AbstractClientPlayer player = (AbstractClientPlayer)entity;
            ParryAnimations.play(player, motion, speed);
            if (player == mc.player) {
               ClientEvents.setNextMotion(motion.next());
            }

         }
      }
   }

   public static void setState(S2CCooldownPacket msg) {
      ClientParryState.set(msg.windowRemaining(), msg.windowTicks(), msg.cooldownTotal(), msg.cooldownRemaining(), msg.attemptCooldown());
   }

   public static void parrySuccess() {
      if (ParryConfig.SCREEN_FLASH.get()) {
         ParryScreenFlash.trigger();
      }

      ClientParryState.onParrySuccess();
   }

   private ClientPacketHandler() {
   }
}

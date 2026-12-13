package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.compat.BetterCombatCompat;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.RollPackets;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class RollClient {
   private static final int DASH_TICKS = 5;
   private static final int LAYER_PRIORITY = 3000;
   private static final ResourceLocation LAYER = EomcraftTweaks.id("roll_layer");
   private static int dashTicks = 0;
   private static boolean stopAfterDash = false;
   private static Vec3 dashVelocity = Vec3.ZERO;
   private static Vec3 dashDir = Vec3.ZERO;
   private static boolean wasSprinting = false;
   private static final double SPRINT_CARRY = 0.156D;
   private static final double WALK_CARRY = 0.12D;
   private static int cooldown = 0;
   private static int cooldownTotal = 1;
   private static int readyFlash = 0;
   public static final int FLASH_TICKS = 6;

   public static void registerLayer() {
      PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 3000, (p) -> new RollClient.RollLayer());
   }

   public static void tryRoll(LocalPlayer player) {
      if (cooldown <= 0 && dashTicks <= 0) {
         if (!player.isSpectator() && !player.isSleeping() && !player.isPassenger() && !player.isFallFlying() && !player.getAbilities().flying) {
            Input input = player.input;
            int forward = (input.up ? 1 : 0) - (input.down ? 1 : 0);
            int strafe = (input.left ? 1 : 0) - (input.right ? 1 : 0);
            if (forward == 0 && strafe == 0) {
               forward = -1;
            }

            RollPackets.Direction direction = forward > 0 ? RollPackets.Direction.FORWARD : (forward < 0 ? RollPackets.Direction.BACKWARD : (strafe > 0 ? RollPackets.Direction.LEFT : RollPackets.Direction.RIGHT));
            double distance = forward < 0 ? (Double)ParryConfig.ROLL_BACK_DISTANCE.get() : (Double)ParryConfig.ROLL_DISTANCE.get();
            float yaw = player.getYRot() * 0.017453292F;
            double sin = (double)Mth.sin(yaw);
            double cos = (double)Mth.cos(yaw);
            Vec3 dir = (new Vec3((double)strafe * cos - (double)forward * sin, 0.0D, (double)forward * cos + (double)strafe * sin)).normalize();
            dashDir = dir;
            dashVelocity = dir.scale(distance / 5.0D);
            wasSprinting = player.isSprinting();
            dashTicks = 5;
            cooldownTotal = Math.max(1, ParryConfig.ROLL_COOLDOWN_TICKS.get());
            cooldown = ParryConfig.ROLL_COOLDOWN_TICKS.get();
            readyFlash = 0;
            boolean interruptedAttack = BetterCombatCompat.cancelSwingIfAttacking();
            if (!interruptedAttack) {
               play(player, direction);
            }

            ParryNetwork.sendToServer(new RollPackets.Roll(direction, !interruptedAttack));
         }
      }
   }

   public static void setCooldown(int remaining, int total) {
      cooldownTotal = Math.max(1, total);
      if (cooldown > 0 && remaining == 0) {
         readyFlash = 6;
      }

      cooldown = Math.max(0, remaining);
   }

   public static float progress(float partialTick) {
      return cooldown <= 0 ? 1.0F : Mth.clamp(1.0F - ((float)cooldown - partialTick) / (float)cooldownTotal, 0.0F, 1.0F);
   }

   public static float flash(float partialTick) {
      return readyFlash <= 0 ? 0.0F : Math.max(0.0F, ((float)readyFlash - partialTick) / 6.0F);
   }

   public static void playOn(int entityId, RollPackets.Direction direction) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Entity entity = mc.level.getEntity(entityId);
         if (entity instanceof AbstractClientPlayer) {
            AbstractClientPlayer player = (AbstractClientPlayer)entity;
            if (player != mc.player) {
               play(player, direction);
            }
         }

      }
   }

   private static void play(AbstractClientPlayer player, RollPackets.Direction direction) {
      KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(direction.animation);
      if (anim != null) {
         IAnimation leftHanded_ = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER);
         if (leftHanded_ instanceof RollClient.RollLayer) {
            RollClient.RollLayer layer = (RollClient.RollLayer)leftHanded_;
            boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
            layer.mirror.setEnabled(direction.mirrored != leftHanded);
            layer.setAnimation((new KeyframeAnimationPlayer(anim)).setFirstPersonMode(FirstPersonMode.NONE).setFirstPersonConfiguration(new FirstPersonConfiguration(false, false, false, false)));
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && !mc.isPaused()) {
            while(ClientSetup.ROLL_KEY.consumeClick()) {
               tryRoll(player);
            }

            if (cooldown > 0) {
               if (--cooldown == 0) {
                  readyFlash = 6;
               }
            } else if (readyFlash > 0) {
               --readyFlash;
            }

            if (dashTicks > 0) {
               --dashTicks;
               player.setDeltaMovement(dashVelocity.x, player.getDeltaMovement().y, dashVelocity.z);
               if (dashTicks == 0) {
                  stopAfterDash = true;
               }
            } else if (stopAfterDash) {
               stopAfterDash = false;
               Input input = player.input;
               boolean moving = input.up || input.down || input.left || input.right;
               if (moving) {
                  if (wasSprinting && input.up) {
                     player.setSprinting(true);
                  }

                  double carry = player.isSprinting() ? 0.156D : 0.12D;
                  player.setDeltaMovement(dashDir.x * carry, player.getDeltaMovement().y, dashDir.z * carry);
               } else {
                  player.setDeltaMovement(0.0D, player.getDeltaMovement().y, 0.0D);
               }
            }

         }
      }
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent event) {
      if (dashTicks > 0) {
         Input input = event.getInput();
         input.forwardImpulse = wasSprinting ? 1.0E-4F : 0.0F;
         input.leftImpulse = 0.0F;
         input.jumping = false;
      }
   }

   @SubscribeEvent
   public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
      dashTicks = 0;
      cooldown = 0;
      readyFlash = 0;
      stopAfterDash = false;
   }

   private RollClient() {
   }

   private static final class RollLayer extends ModifierLayer<IAnimation> {
      final MirrorModifier mirror = new MirrorModifier(false);

      RollLayer() {
         this.addModifierBefore(this.mirror);
      }
   }
}

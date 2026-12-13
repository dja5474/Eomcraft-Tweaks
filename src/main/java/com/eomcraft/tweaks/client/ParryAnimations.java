package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.network.S2CParryAnimPacket;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.api.layered.modifier.SpeedModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

public final class ParryAnimations {
   public static final ResourceLocation LAYER = EomcraftTweaks.id("parry_layer");

   public static void registerLayer() {
      PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 2500, ParryAnimations::createLayer);
   }

   private static IAnimation createLayer(AbstractClientPlayer player) {
      return new ParryAnimations.ParryLayer();
   }

   public static void play(AbstractClientPlayer player, S2CParryAnimPacket.Motion motion, float speed) {
      KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(motion.animation);
      if (anim != null) {
         IAnimation data = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER);
         if (data instanceof ParryAnimations.ParryLayer) {
            ParryAnimations.ParryLayer layer = (ParryAnimations.ParryLayer)data;
            layer.mirror.setEnabled(player.getMainArm() == HumanoidArm.LEFT);
            layer.speed.speed = speed;
            KeyframeAnimationPlayer animPlayer = (new KeyframeAnimationPlayer(anim)).setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL).setFirstPersonConfiguration(new FirstPersonConfiguration(true, false, true, false));
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(3, Ease.INOUTSINE), animPlayer);
         }
      }
   }

   private ParryAnimations() {
   }

   private static final class ParryLayer extends ModifierLayer<IAnimation> {
      final MirrorModifier mirror = new MirrorModifier(false);
      final SpeedModifier speed = new SpeedModifier(1.0F);

      ParryLayer() {
         this.addModifierBefore(this.mirror);
         this.addModifierBefore(this.speed);
      }
   }
}

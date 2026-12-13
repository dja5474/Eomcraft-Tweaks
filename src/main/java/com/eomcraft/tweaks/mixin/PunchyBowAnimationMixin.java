package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.BowPullTime;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Punchy first-person bow draw animation plays at a fixed speed made for a 1 second (20 tick) draw. Scale its playback
 * speed (and resume point) by ranged_weapon:pull_time, so a shorter pull time plays the draw faster.
 */
@Pseudo
@Mixin(targets = "punchy.client.state.BowStateMachine", remap = false)
public abstract class PunchyBowAnimationMixin {
    private static float eomcraft_tweaks$speedFactor() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 1.0F : 20.0F / BowPullTime.pullTicks(mc.player);
    }

    @ModifyArg(method = "playDrawPlayback", remap = false, require = 0, index = 1,
               at = @At(value = "INVOKE", target = "Lpunchy/client/animation/PoseHandler;playVariationAtTime(Lpunchy/client/animation/data/AnimationClip;FZFFZ)V", remap = false))
    private float eomcraft_tweaks$variationSpeed(float speed) {
        return speed * eomcraft_tweaks$speedFactor();
    }

    @ModifyArg(method = "playDrawPlayback", remap = false, require = 0, index = 1,
               at = @At(value = "INVOKE", target = "Lpunchy/client/animation/PoseHandler;play(Lpunchy/client/animation/data/AnimationClip;FZZ)V", remap = false))
    private float eomcraft_tweaks$playSpeed(float speed) {
        return speed * eomcraft_tweaks$speedFactor();
    }

    /** Resume time = drawTicks / 20 seconds at normal speed; with the scaled speed it is drawTicks / pullTicks. */
    @ModifyConstant(method = "playDrawPlayback", remap = false, require = 0, constant = @Constant(floatValue = 20.0F))
    private float eomcraft_tweaks$resumeScale(float twenty) {
        return twenty / eomcraft_tweaks$speedFactor();
    }
}

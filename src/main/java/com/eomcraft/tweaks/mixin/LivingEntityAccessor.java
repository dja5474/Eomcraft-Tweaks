package com.eomcraft.tweaks.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastHurt")
    float eomcraft_tweaks$getLastHurt();

    @Accessor("lastHurt")
    void eomcraft_tweaks$setLastHurt(float var1);
}

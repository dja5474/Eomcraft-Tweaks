package com.eomcraft.tweaks.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
    @Accessor("xpos")
    void eomcraft_tweaks$setXpos(double var1);

    @Accessor("ypos")
    void eomcraft_tweaks$setYpos(double var1);
}

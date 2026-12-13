package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.client.GradePlate;
import com.eomcraft.tweaks.refine.RefineGrade;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow
    protected ItemStack lastToolHighlight;
    @Shadow
    protected int screenWidth;

    @Redirect(
        method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"
        )
    )
    private int eomcraft_tweaks$drawName(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        RefineGrade grade = RefineGrade.of(this.lastToolHighlight);
        if (grade == null) {
            return g.drawString(font, text, x, y, color);
        }

        int plate = GradePlate.width(grade);
        int start = (this.screenWidth - plate - font.width(text)) / 2;
        float alpha = (color >>> 24 & 0xFF) / 255.0F;
        RenderSystem.enableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        GradePlate.draw(g, grade, start, y);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        return g.drawString(font, text, start + plate, y, color);
    }
}

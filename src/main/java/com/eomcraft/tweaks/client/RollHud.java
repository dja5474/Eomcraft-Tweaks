package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class RollHud implements IGuiOverlay {
    private static final ResourceLocation FULL = EomcraftTweaks.id("textures/gui/roll_arrow.png");
    private static final ResourceLocation EMPTY = EomcraftTweaks.id("textures/gui/roll_arrow_empty.png");
    private static final ResourceLocation FLASH = EomcraftTweaks.id("textures/gui/roll_arrow_flash.png");
    private static final int W = 9;
    private static final int H = 10;

    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && !mc.options.hideGui && !player.isSpectator()) {
            int shieldX = ParryHud.iconX(mc, player, screenWidth);
            boolean right = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
            int gap = (Integer)ParryConfig.ROLL_HUD_GAP.get();
            int x = right ? shieldX + 9 + gap : shieldX - gap - 9;
            int y = ParryHud.iconY(screenHeight);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            float progress = RollClient.progress(partialTick);
            if (progress >= 1.0F) {
                g.blit(FULL, x, y, 0.0F, 0.0F, 9, 10, 9, 10);
            } else {
                g.blit(EMPTY, x, y, 0.0F, 0.0F, 9, 10, 9, 10);
                int filled = (int)(progress * 10.0F);
                if (filled > 0) {
                    int v = 10 - filled;
                    g.blit(FULL, x, y + v, 0.0F, v, 9, filled, 9, 10);
                }
            }

            float flash = RollClient.flash(partialTick);
            if (flash > 0.0F) {
                g.setColor(1.0F, 1.0F, 1.0F, flash * 0.8F);
                g.blit(FLASH, x, y, 0.0F, 0.0F, 9, 10, 9, 10);
                g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            }

            RenderSystem.disableBlend();
        }
    }
}

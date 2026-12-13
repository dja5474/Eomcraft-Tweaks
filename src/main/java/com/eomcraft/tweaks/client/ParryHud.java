package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class ParryHud implements IGuiOverlay {
    private static final ResourceLocation FULL = EomcraftTweaks.id("textures/gui/parry_shield.png");
    private static final ResourceLocation EMPTY = EomcraftTweaks.id("textures/gui/parry_shield_empty.png");
    private static final ResourceLocation FLASH = EomcraftTweaks.id("textures/gui/parry_shield_flash.png");
    private static final int W = 9;
    private static final int H = 10;

    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && !mc.options.hideGui && !player.isSpectator()) {
            int x = iconX(mc, player, screenWidth);
            int y = iconY(screenHeight);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (ClientParryState.isActive()) {
                renderActive(g, player, x, y, partialTick);
                RenderSystem.disableBlend();
            } else {
                float progress = ClientParryState.progress(partialTick);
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

                float flash = ClientParryState.flash(partialTick);
                if (flash > 0.0F) {
                    g.setColor(1.0F, 1.0F, 1.0F, flash * 0.8F);
                    g.blit(FLASH, x, y, 0.0F, 0.0F, 9, 10, 9, 10);
                    g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                }

                RenderSystem.disableBlend();
            }
        }
    }

    private static void renderActive(GuiGraphics g, Player player, int x, int y, float partialTick) {
        float time = player.tickCount + partialTick;
        float pulse = 0.5F + 0.5F * (float)Math.sin(time * 1.6F);
        float hit = ClientParryState.hitPulse(partialTick);
        PoseStack pose = g.pose();
        pose.pushPose();
        float scale = 1.0F + 0.3F * hit;
        pose.translate(x + 4.5F, y + 5.0F, 0.0F);
        pose.scale(scale, scale, 1.0F);
        pose.translate(-4.5F, -5.0F, 0.0F);
        g.setColor(0.94F, 0.79F, 0.53F, 0.35F + 0.35F * pulse);
        g.blit(FLASH, -1, 0, 0.0F, 0.0F, 9, 10, 9, 10);
        g.blit(FLASH, 1, 0, 0.0F, 0.0F, 9, 10, 9, 10);
        g.blit(FLASH, 0, -1, 0.0F, 0.0F, 9, 10, 9, 10);
        g.blit(FLASH, 0, 1, 0.0F, 0.0F, 9, 10, 9, 10);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.blit(FULL, 0, 0, 0.0F, 0.0F, 9, 10, 9, 10);
        g.setColor(0.94F, 0.79F, 0.53F, 0.3F + 0.25F * pulse);
        g.blit(FLASH, 0, 0, 0.0F, 0.0F, 9, 10, 9, 10);
        if (hit > 0.0F) {
            g.setColor(1.0F, 1.0F, 1.0F, hit * 0.9F);
            g.blit(FLASH, 0, 0, 0.0F, 0.0F, 9, 10, 9, 10);
        }

        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        int barY = y + 10 + 1;
        int filled = Math.round(9.0F * ClientParryState.windowProgress(partialTick));
        g.fill(x, barY, x + 9, barY + 1, -14020844);
        if (filled > 0) {
            g.fill(x, barY, x + filled, barY + 1, -996985);
        }
    }

    static int iconX(Minecraft mc, Player player, int screenWidth) {
        int center = screenWidth / 2;
        int offset = 6;
        if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            offset += 22;
        }

        boolean right = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        return (right ? center + 91 + offset : center - 91 - offset - 9) + (Integer)ParryConfig.HUD_OFFSET_X.get();
    }

    static int iconY(int screenHeight) {
        return screenHeight - 16 + (Integer)ParryConfig.HUD_OFFSET_Y.get();
    }
}

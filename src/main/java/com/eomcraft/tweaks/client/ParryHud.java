package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class ParryHud implements IGuiOverlay {
    private static final int W = 13;
    static final int H = 15;
    private static final GaugeSprite GAUGE = new GaugeSprite(EomcraftTweaks.id("textures/gui/parry_gauge.png"), W, H);
    private static final ResourceLocation GLOW = EomcraftTweaks.id("textures/gui/parry_gauge_glow.png");

    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && !mc.options.hideGui && !player.isSpectator()) {
            float alpha = ClientParryState.hudAlpha(partialTick);
            if (alpha <= 0.0F) {
                return;
            }

            // 핫바 쪽에 구르기 게이지, 그 바깥쪽에 패링 게이지
            int rollX = RollHud.iconX(mc, player, screenWidth);
            int gap = ParryConfig.ROLL_HUD_GAP.get();
            int x = RollHud.onRight(player) ? rollX + RollHud.W + gap : rollX - gap - W;
            int y = RollHud.iconY(screenHeight, H);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (ClientParryState.isActive()) {
                renderActive(g, player, x, y, partialTick);
                RenderSystem.disableBlend();
            } else {
                g.setColor(1.0F, 1.0F, 1.0F, alpha);
                GAUGE.draw(g, x, y, ClientParryState.progress(partialTick), ClientParryState.flash(partialTick));
                g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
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
        pose.translate(x + W / 2.0F, y + H / 2.0F, 0.0F);
        pose.scale(scale, scale, 1.0F);
        pose.translate(-W / 2.0F, -H / 2.0F, 0.0F);
        g.setColor(0.94F, 0.79F, 0.53F, 0.35F + 0.35F * pulse);
        g.blit(GLOW, -1, 0, 0.0F, 0.0F, W, H, W, H);
        g.blit(GLOW, 1, 0, 0.0F, 0.0F, W, H, W, H);
        g.blit(GLOW, 0, -1, 0.0F, 0.0F, W, H, W, H);
        g.blit(GLOW, 0, 1, 0.0F, 0.0F, W, H, W, H);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        GAUGE.drawFull(g, 0, 0);
        g.setColor(0.94F, 0.79F, 0.53F, 0.3F + 0.25F * pulse);
        g.blit(GLOW, 0, 0, 0.0F, 0.0F, W, H, W, H);
        if (hit > 0.0F) {
            g.setColor(1.0F, 1.0F, 1.0F, hit * 0.9F);
            g.blit(GLOW, 0, 0, 0.0F, 0.0F, W, H, W, H);
        }

        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        int barY = y + H + 1;
        int filled = Math.round(W * ClientParryState.windowProgress(partialTick));
        g.fill(x, barY, x + W, barY + 1, -14020844);
        if (filled > 0) {
            g.fill(x, barY, x + filled, barY + 1, -996985);
        }
    }
}

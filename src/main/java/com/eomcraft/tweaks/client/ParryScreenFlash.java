package com.eomcraft.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class ParryScreenFlash implements IGuiOverlay {
    private static final int DURATION = 7;
    private static int ticksLeft = 0;

    public static void trigger() {
        ticksLeft = 7;
    }

    public static void tick() {
        if (ticksLeft > 0) {
            ticksLeft--;
        }
    }

    public static void reset() {
        ticksLeft = 0;
    }

    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        if (ticksLeft > 0 && !Minecraft.getInstance().options.hideGui) {
            float t = Math.max(0.0F, (ticksLeft - partialTick) / 7.0F);
            float k = t * t;
            int center = argb(0.38F * k, 255, 250, 228);
            int edge = argb(0.65F * k, 255, 236, 180);
            g.fill(0, 0, width, height, center);
            int band = Math.max(height / 5, 1);
            int clear = argb(0.0F, 255, 236, 180);
            g.fillGradient(0, 0, width, band, edge, clear);
            g.fillGradient(0, height - band, width, height, clear, edge);
        }
    }

    private static int argb(float a, int r, int gr, int b) {
        int ai = Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F);
        return ai << 24 | r << 16 | gr << 8 | b;
    }
}

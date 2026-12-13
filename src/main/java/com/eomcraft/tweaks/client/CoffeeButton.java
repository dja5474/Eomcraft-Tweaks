package com.eomcraft.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class CoffeeButton extends AbstractButton {
    private final Runnable onPress;
    private final boolean danger;

    public CoffeeButton(int x, int y, int width, int height, Component message, Runnable onPress, boolean danger) {
        super(x, y, width, height, message);
        this.onPress = onPress;
        this.danger = danger;
    }

    public CoffeeButton(int x, int y, int width, int height, Component message, Runnable onPress) {
        this(x, y, width, height, message, onPress, false);
    }

    public void onPress() {
        this.onPress.run();
    }

    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int fill;
        if (!this.active) {
            fill = -11652304;
        } else if (this.danger) {
            fill = this.isHoveredOrFocused() ? -5354940 : -7456202;
        } else {
            fill = this.isHoveredOrFocused() ? -6526372 : -8301238;
        }

        CoffeeGui.button(g, this.getX(), this.getY(), this.width, this.height, fill);
        Font font = Minecraft.getInstance().font;
        int color = this.active ? 14926502 : 10122344;
        g.drawCenteredString(font, this.getMessage(), this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, color);
    }

    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}

package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.refine.RefineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class RefineScreen extends AbstractContainerScreen<RefineMenu> {
    static final ResourceLocation TEXTURE = new ResourceLocation("eomcraft_tweaks", "textures/gui/refine.png");
    private static final int BUTTON_X = 33;
    private static final int BUTTON_Y = 22;
    private static final int BUTTON_W = 110;
    private static final int BUTTON_H = 16;
    private static final int TEXT_TITLE = 15255976;
    private RefineScreen.RefineButton refine;

    public RefineScreen(RefineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    protected void init() {
        super.init();
        this.topPos = Math.max(26, this.topPos);
        this.refine = (RefineScreen.RefineButton)this.addRenderableWidget(new RefineScreen.RefineButton(this.leftPos + 33, this.topPos + 22));
    }

    protected void containerTick() {
        super.containerTick();
        this.refine.active = ((RefineMenu)this.menu).canRefine();
    }

    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        AnvilTabs.render(g, this.font, this.leftPos, this.topPos, true, mouseX, mouseY);
    }

    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, (this.imageWidth - this.font.width(this.title)) / 2, 9, 15255976, false);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        AnvilTabs.renderTooltip(g, this.font, this.leftPos, this.topPos, mouseX, mouseY);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && AnvilTabs.overTab(this.leftPos, this.topPos, false, mouseX, mouseY)) {
            AnvilTabs.switchTab(false);
            return true;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    private class RefineButton extends AbstractButton {
        RefineButton(int x, int y) {
            super(x, y, 110, 16, Component.translatable("gui.eomcraft_tweaks.refine_button"));
        }

        public void onPress() {
            RefineScreen.this.minecraft.gameMode.handleInventoryButtonClick(((RefineMenu)RefineScreen.this.menu).containerId, 0);
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.blit(RefineScreen.TEXTURE, this.getX(), this.getY(), 0, this.active ? 166 : 182, 110, 16);
            if (this.active && this.isHoveredOrFocused()) {
                g.fill(this.getX() + 2, this.getY() + 2, this.getX() + 110 - 2, this.getY() + 16 - 2, 822083583);
            }

            int color = this.active ? 3807762 : 9071200;
            g.drawString(
                RefineScreen.this.font,
                this.getMessage(),
                this.getX() + (110 - RefineScreen.this.font.width(this.getMessage())) / 2,
                this.getY() + 4,
                color,
                false
            );
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}

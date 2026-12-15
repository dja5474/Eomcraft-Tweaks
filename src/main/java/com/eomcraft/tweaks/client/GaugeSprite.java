package com.eomcraft.tweaks.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * 세로로 프레임을 이어 붙인 게이지 텍스처(패링·구르기 공용).
 * 0 = 빈 상태, 1~15 = 차오르는 중, 16 = 가득 참, 17~19 = 완충 순간의 번쩍임, 20 = 가득 참.
 */
record GaugeSprite(ResourceLocation texture, int width, int height) {
    private static final int FRAMES = 21;
    private static final int FULL = 16;
    private static final int READY_FRAMES = 3;

    /** @param progress 충전 정도(0~1), @param flash 완충 직후 1에서 0으로 줄어드는 값 */
    void draw(GuiGraphics g, int x, int y, float progress, float flash) {
        int frame;
        if (progress < 1.0F) {
            frame = Math.max(0, Math.min(FULL - 1, (int)(progress * FULL)));
        } else if (flash > 0.0F) {
            frame = FULL + 1 + Math.min(READY_FRAMES - 1, (int)((1.0F - flash) * READY_FRAMES));
        } else {
            frame = FULL;
        }
        this.drawFrame(g, x, y, frame);
    }

    void drawFull(GuiGraphics g, int x, int y) {
        this.drawFrame(g, x, y, FULL);
    }

    private void drawFrame(GuiGraphics g, int x, int y, int frame) {
        g.blit(this.texture, x, y, 0.0F, frame * this.height, this.width, this.height, this.width, this.height * FRAMES);
    }
}

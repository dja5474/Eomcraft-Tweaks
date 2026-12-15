package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.ParryConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class RollHud implements IGuiOverlay {
    private static final GaugeSprite GAUGE = new GaugeSprite(EomcraftTweaks.id("textures/gui/roll_gauge.png"), 9, 12);
    /** 패링 게이지와 세로 높이가 같아지도록 확대한다. */
    private static final int H = ParryHud.H;
    private static final float SCALE = (float)H / GAUGE.height();
    /** 확대한 뒤 화면에서 차지하는 너비. */
    static final int W = Mth.ceil(GAUGE.width() * SCALE);
    /** 아이콘의 세로 중심이 화면 아래에서 떨어진 거리(핫바 가운데). */
    private static final int CENTER_FROM_BOTTOM = 11;

    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && !mc.options.hideGui && !player.isSpectator()) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(iconX(mc, player, screenWidth), iconY(screenHeight, H), 0.0F);
            pose.scale(SCALE, SCALE, 1.0F);
            GAUGE.draw(g, 0, 0, RollClient.progress(partialTick), RollClient.flash(partialTick));
            pose.popPose();
            RenderSystem.disableBlend();
        }
    }

    /** 게이지들이 핫바 오른쪽에 놓이는지(왼손잡이면 왼쪽). */
    static boolean onRight(Player player) {
        return player.getMainArm() == HumanoidArm.RIGHT;
    }

    static int iconX(Minecraft mc, Player player, int screenWidth) {
        int center = screenWidth / 2;
        int offset = 6;
        if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            offset += 22;
        }

        return (onRight(player) ? center + 91 + offset : center - 91 - offset - W) + ParryConfig.HUD_OFFSET_X.get();
    }

    static int iconY(int screenHeight, int height) {
        return screenHeight - CENTER_FROM_BOTTOM - (height + 1) / 2 + ParryConfig.HUD_OFFSET_Y.get();
    }
}

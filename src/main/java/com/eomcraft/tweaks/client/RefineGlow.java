package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.refine.RefineGrade;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public final class RefineGlow {
    private static final int RAYS = 9;
    private static final float LENGTH = 0.5F;
    private static final float WIDTH = 0.25F;
    private static final float LENGTH_VARIATION = 0.1F;
    private static final float WIDTH_VARIATION = 0.05F;
    private static final int LENGTH_VARIATION_COUNT = 3;
    private static final int WIDTH_VARIATION_COUNT = 2;
    private static final float PULSE_LENGTH_MIN = 0.9F;
    private static final float PULSE_LENGTH_MAX = 1.1F;
    private static final float PULSE_WIDTH_MIN = 0.33F;
    private static final float PULSE_WIDTH_MAX = 1.5F;
    private static final int PULSE_TICKS = 80;
    private static final int ROTATION_TICKS = 400;

    public static void render(GuiGraphics g, ItemStack stack) {
        if (!stack.isEmpty() && ParryConfig.SPEC.isLoaded() && (Boolean)ParryConfig.REFINE_GLOW.get()) {
            RefineGrade grade = RefineGrade.of(stack);
            if (grade != null) {
                float time = (float)Util.getMillis() / 50.0F;
                int offset = Math.floorMod(stack.getItem().hashCode() * 31 + grade.ordinal(), Math.max(80, 400));
                float pulse = ((float)Math.sin((time + offset) * Math.PI * 2.0 / 80.0) + 1.0F) / 2.0F;
                float lengthScale = 0.9F + 0.20000005F * pulse;
                float widthScale = 0.33F + 1.17F * pulse;
                float rotation = (float)((time + offset) * Math.PI * 2.0 / 400.0);
                float intensity = ((Double)ParryConfig.REFINE_GLOW_INTENSITY.get()).floatValue();
                VertexConsumer buffer = g.bufferSource().getBuffer(RefineGlow.GlowRenderType.RAYS);
                PoseStack pose = g.pose();

                for (int i = 0; i < 9; i++) {
                    float length = lengthScale * (0.5F + i % 3 * 0.1F);
                    float width = widthScale * (0.25F + i % 2 * 0.05F);
                    pose.pushPose();
                    pose.mulPose(Axis.ZP.rotation((float)(i * Math.PI * 2.0 / 9.0) + rotation));
                    ray(buffer, pose.last().pose(), length, width, grade.color, intensity);
                    pose.popPose();
                }
            }
        }
    }

    private static void ray(VertexConsumer buffer, Matrix4f matrix, float length, float width, int rgb, float intensity) {
        int r = rgb >> 16 & 0xFF;
        int gr = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        int a = (int)(intensity * 255.0F);
        buffer.vertex(matrix, 0.0F, 0.0F, 0.0F).color(r, gr, b, a).endVertex();
        buffer.vertex(matrix, width, length, 0.0F).color(r, gr, b, 0).endVertex();
        buffer.vertex(matrix, -width, length, 0.0F).color(r, gr, b, 0).endVertex();
    }

    private RefineGlow() {
    }

    private static final class GlowRenderType extends RenderType {
        static final RenderType RAYS = create(
            "eomcraft_tweaks_refine_rays",
            DefaultVertexFormat.POSITION_COLOR,
            Mode.TRIANGLES,
            256,
            false,
            true,
            CompositeState.builder()
                .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                .setTransparencyState(LIGHTNING_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false)
        );

        private GlowRenderType(String name, VertexFormat format, Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}

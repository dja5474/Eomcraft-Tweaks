package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.refine.RefineGrade;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class GradePlate {
    private static final int GAP = 3;
    private static final int BAR_ROW = 3;
    private static final int[][] SIZES = new int[][]{{41, 11}, {49, 11}, {43, 11}, {45, 11}, {55, 11}, {45, 12}, {49, 12}};
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[RefineGrade.values().length];
    private static final ResourceLocation FONT;

    public static int width(RefineGrade grade) {
        return SIZES[grade.ordinal()][0] + 3;
    }

    public static void draw(GuiGraphics g, RefineGrade grade, int x, int textY) {
        int[] size = SIZES[grade.ordinal()];
        g.blit(TEXTURES[grade.ordinal()], x, textY - 3, 0.0F, 0.0F, size[0], size[1], size[0], size[1]);
    }

    public static Component glyph(RefineGrade grade) {
        return Component.literal(String.valueOf((char)(57600 + grade.ordinal()))).withStyle(s -> s.withFont(FONT).withColor(16777215));
    }

    private GradePlate() {
    }

    static {
        for (RefineGrade grade : RefineGrade.values()) {
            TEXTURES[grade.ordinal()] = new ResourceLocation("eomcraft_tweaks", "textures/gui/grade_plates/" + grade.id() + ".png");
        }

        FONT = new ResourceLocation("eomcraft_tweaks", "grade_plates");
    }

    @EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE, value = Dist.CLIENT)
    public static final class Tooltips {
        @SubscribeEvent
        public static void onTooltip(ItemTooltipEvent event) {
            RefineGrade grade = RefineGrade.of(event.getItemStack());
            List<Component> lines = event.getToolTip();
            if (grade != null && !lines.isEmpty()) {
                lines.set(0, Component.empty().append(GradePlate.glyph(grade)).append(" ").append(lines.get(0)));
            }
        }
    }
}

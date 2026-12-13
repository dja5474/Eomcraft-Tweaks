package com.eomcraft.tweaks.client;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class CoffeeGui {
   public static final int OUTLINE = -13429996;
   public static final int BEVEL_LIGHT = -5406094;
   public static final int BEVEL_DARK = -10734552;
   public static final int BACKGROUND = -12379616;
   public static final int TOOLTIP_BG = -265155561;
   public static final int TOOLTIP_BORDER = -5734826;
   public static final int TOOLTIP_BORDER_DARK = -9745874;
   public static final int BAR_BACK = -16044501;
   public static final int BAR_FILL = -12603748;
   public static final int BAR_FILL_LIGHT = -9448512;
   public static final int TEXT = 14926502;
   public static final int TEXT_TITLE = 15780231;
   public static final int TEXT_MUTED = 10122344;
   public static final int TEXT_GOOD = 10474378;
   public static final int TEXT_BAD = 15038570;
   public static final int TEXT_HEALTH = 15633020;
   public static final int TEXT_DAMAGE = 8376512;
   public static final int TEXT_SPELL = 13214440;
   public static final int TEXT_MANA = 9418992;
   public static final int INSET = -14020844;
   public static final int INSET_EDGE = -9483711;
   public static final int BUTTON = -8301238;
   public static final int BUTTON_HOVER = -6526372;
   public static final int BUTTON_DISABLED = -11652304;
   public static final int BUTTON_DANGER = -7456202;
   public static final int BUTTON_DANGER_HOVER = -5354940;

   public static void panel(GuiGraphics g, int x, int y, int w, int h) {
      g.fill(x + 1, y, x + w - 1, y + 1, -13429996);
      g.fill(x + 1, y + h - 1, x + w - 1, y + h, -13429996);
      g.fill(x, y + 1, x + 1, y + h - 1, -13429996);
      g.fill(x + w - 1, y + 1, x + w, y + h - 1, -13429996);
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, -12379616);
      g.fill(x + 2, y + 1, x + w - 2, y + 2, -5406094);
      g.fill(x + 1, y + 2, x + 2, y + h - 2, -5406094);
      g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, -10734552);
      g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, -10734552);
   }

   public static void inset(GuiGraphics g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, -14020844);
      g.fill(x, y, x + w, y + 1, -13429996);
      g.fill(x, y, x + 1, y + h, -13429996);
      g.fill(x + 1, y + h - 1, x + w, y + h, -9483711);
      g.fill(x + w - 1, y + 1, x + w, y + h, -9483711);
   }

   public static void button(GuiGraphics g, int x, int y, int w, int h, int fill) {
      g.fill(x + 1, y, x + w - 1, y + h, -13429996);
      g.fill(x, y + 1, x + w, y + h - 1, -13429996);
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
      g.fill(x + 1, y + 1, x + w - 1, y + 2, 822083583);
      g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 1073741824);
   }

   public static void bar(GuiGraphics g, int x, int y, int w, int h, float progress) {
      g.fill(x, y, x + w, y + h, -16044501);
      int filled = Math.round((float)w * Math.max(0.0F, Math.min(1.0F, progress)));
      if (filled > 0) {
         g.fill(x, y, x + filled, y + h, -12603748);
         g.fill(x, y, x + filled, y + 1, -9448512);
      }
   }

   public static void tooltip(GuiGraphics g, Font font, List<Component> lines, int mouseX, int mouseY, int screenW, int screenH) {
      if (!lines.isEmpty()) {
         int width = 0;

         for(Component line : lines) {
            width = Math.max(width, font.width(line));
         }

         int lineH = 9 + 1;
         int height = lines.size() * lineH - 1;
         int x = mouseX + 12;
         int y = mouseY - 12;
         if (x + width + 4 > screenW) {
            x = mouseX - 16 - width;
         }

         if (y + height + 4 > screenH) {
            y = screenH - height - 4;
         }

         if (y < 4) {
            y = 4;
         }

         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 400.0F);
         int x0 = x - 3;
         int y0 = y - 3;
         int x1 = x + width + 3;
         int y1 = y + height + 3;
         g.fill(x0 + 1, y0, x1 - 1, y1, -265155561);
         g.fill(x0, y0 + 1, x1, y1 - 1, -265155561);
         g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, -5734826);
         g.fill(x0 + 1, y0 + 2, x0 + 2, y1 - 1, -5734826);
         g.fill(x0 + 2, y1 - 2, x1 - 1, y1 - 1, -9745874);
         g.fill(x1 - 2, y0 + 2, x1 - 1, y1 - 2, -9745874);

         for(int i = 0; i < lines.size(); ++i) {
            g.drawString(font, (Component)lines.get(i), x, y + i * lineH, 14926502, true);
         }

         g.pose().popPose();
      }
   }

   private CoffeeGui() {
   }
}

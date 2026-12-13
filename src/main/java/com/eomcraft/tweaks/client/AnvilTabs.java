package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.mixin.MouseHandlerAccessor;
import com.eomcraft.tweaks.network.C2SAnvilTabPacket;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.refine.RefineGrade;
import com.eomcraft.tweaks.refine.RefineStats;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class AnvilTabs {
   public static final int TAB_W = 24;
   public static final int TAB_H = 24;
   private static final ResourceLocation TABS = new ResourceLocation("eomcraft_tweaks", "textures/gui/inventory_tabs.png");
   private static final ResourceLocation ANVIL_ICON = new ResourceLocation("eomcraft_tweaks", "textures/gui/anvil_tabs_icon.png");
   private static final ResourceLocation REFINE_ICON = new ResourceLocation("eomcraft_tweaks", "textures/gui/reforge_tabs_icon.png");
   private static final int U_SELECTED = 48;
   private static final int U_HOVER = 72;
   private static final int U_UNSELECTED = 168;
   private static final int SELECTED_H = 27;
   private static final int UNSELECTED_H = 21;
   private static double cursorX;
   private static double cursorY;
   private static long cursorSavedAt;

   private static int tabX(int left, boolean refineTab) {
      return left + 5 + (refineTab ? 24 : 0);
   }

   public static void render(GuiGraphics g, Font font, int left, int top, boolean refineOpen, int mouseX, int mouseY) {
      for(int pass = 0; pass < 2; ++pass) {
         for(int i = 0; i < 2; ++i) {
            boolean refineTab = i == 1;
            boolean open = refineTab == refineOpen;
            if (open == (pass == 1)) {
               int x = tabX(left, refineTab);
               int iconY;
               if (open) {
                  g.blit(TABS, x, top - 24, 48, 0, 24, 27);
                  iconY = top - 24 + 6;
               } else {
                  boolean hovered = overTab(left, top, refineTab, (double)mouseX, (double)mouseY);
                  g.blit(TABS, x, top - 21, hovered ? 72 : 168, 0, 24, 21);
                  iconY = top - 21 + 4;
               }

               g.blit(refineTab ? REFINE_ICON : ANVIL_ICON, x + 5, iconY, 0.0F, 0.0F, 14, 14, 14, 14);
            }
         }
      }

   }

   public static void renderTooltip(GuiGraphics g, Font font, int left, int top, int mouseX, int mouseY) {
      for(int i = 0; i < 2; ++i) {
         boolean refineTab = i == 1;
         if (overTab(left, top, refineTab, (double)mouseX, (double)mouseY)) {
            g.renderTooltip(font, Component.translatable(refineTab ? "gui.eomcraft_tweaks.tab_refine" : "gui.eomcraft_tweaks.tab_anvil"), mouseX, mouseY);
         }
      }

   }

   public static boolean overTab(int left, int top, boolean refineTab, double mouseX, double mouseY) {
      int x = tabX(left, refineTab);
      int y = top - 24;
      return mouseX >= (double)x && mouseX < (double)(x + 24) && mouseY >= (double)y && mouseY < (double)top;
   }

   public static void click() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   @SubscribeEvent
   public static void onRender(ScreenEvent.Render.Post event) {
      Screen var2 = event.getScreen();
      if (var2 instanceof AnvilScreen screen) {
         render(event.getGuiGraphics(), Minecraft.getInstance().font, screen.getGuiLeft(), screen.getGuiTop(), false, event.getMouseX(), event.getMouseY());
         renderTooltip(event.getGuiGraphics(), Minecraft.getInstance().font, screen.getGuiLeft(), screen.getGuiTop(), event.getMouseX(), event.getMouseY());
      }
   }

   @SubscribeEvent
   public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
      if (event.getButton() == 0) {
         Screen var2 = event.getScreen();
         if (var2 instanceof AnvilScreen) {
            AnvilScreen screen = (AnvilScreen)var2;
            if (!overTab(screen.getGuiLeft(), screen.getGuiTop(), true, event.getMouseX(), event.getMouseY())) {
               return;
            }

            event.setCanceled(true);
            switchTab(true);
            return;
         }
      }

   }

   public static void switchTab(boolean refine) {
      click();
      Minecraft mc = Minecraft.getInstance();
      cursorX = mc.mouseHandler.xpos();
      cursorY = mc.mouseHandler.ypos();
      cursorSavedAt = Util.getMillis();
      ParryNetwork.CHANNEL.sendToServer(new C2SAnvilTabPacket(refine));
   }

   @SubscribeEvent
   public static void onScreenInit(ScreenEvent.Init.Post event) {
      if (cursorSavedAt != 0L) {
         if (event.getScreen() instanceof AnvilScreen || event.getScreen() instanceof RefineScreen) {
            boolean recent = Util.getMillis() - cursorSavedAt < 3000L;
            cursorSavedAt = 0L;
            if (recent) {
               Minecraft mc = Minecraft.getInstance();
               GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), cursorX, cursorY);
               MouseHandlerAccessor mouse = (MouseHandlerAccessor)mc.mouseHandler;
               mouse.eomcraft_tweaks$setXpos(cursorX);
               mouse.eomcraft_tweaks$setYpos(cursorY);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTooltip(ItemTooltipEvent event) {
      RefineGrade grade = RefineGrade.of(event.getItemStack());
      if (grade != null && !event.getToolTip().isEmpty()) {
         List<Component> lines = new ArrayList();
         lines.add(Component.translatable("tooltip.eomcraft_tweaks.refined", new Object[]{grade.displayName()}).withStyle((s) -> s.withColor(11053224)));
         if (RefineStats.active()) {
            List<Component> stats = RefineStats.describe(event.getItemStack());
            if (!stats.isEmpty()) {
               if (Screen.hasShiftDown()) {
                  lines.addAll(stats);
               } else {
                  lines.add(Component.translatable("tooltip.eomcraft_tweaks.refined_shift").withStyle(ChatFormatting.DARK_GRAY));
               }
            }
         }

         event.getToolTip().addAll(1, lines);
      }
   }

   private AnvilTabs() {
   }
}

package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.level.LevelStat;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class LevelBadge {
   private static final int HEIGHT = 17;
   private static final int MIN_WIDTH = 46;

   private static LevelBadge.Bounds bounds(InventoryScreen screen) {
      Font font = Minecraft.getInstance().font;
      Component label = Component.translatable("gui.eomcraft_tweaks.level_badge", new Object[]{ClientLevelState.level()});
      int width = Math.max(46, font.width(label) + 12);
      int x = screen.getGuiLeft() + screen.getXSize() - width;
      int y = Math.max(2, screen.getGuiTop() - 17 - 2);
      return new LevelBadge.Bounds(x, y, width, label);
   }

   @SubscribeEvent
   public static void onRender(ScreenEvent.Render.Post event) {
      Screen g = event.getScreen();
      if (g instanceof InventoryScreen screen) {
         GuiGraphics var8 = event.getGuiGraphics();
         Font font = Minecraft.getInstance().font;
         LevelBadge.Bounds b = bounds(screen);
         int x = b.x();
         int y = b.y();
         int width = b.width();
         CoffeeGui.panel(var8, x, y, width, 17);
         var8.drawString(font, b.label(), x + (width - font.width(b.label())) / 2, y + 4, 15780231, true);
         CoffeeGui.bar(var8, x + 4, y + 17 - 5, width - 8, 2, ClientLevelState.progress());
         if (ClientLevelState.points() > 0) {
            var8.drawString(font, "+", x + width + 3, y + 4, 10474378, true);
         }

         if (b.contains((double)event.getMouseX(), (double)event.getMouseY())) {
            CoffeeGui.tooltip(var8, font, tooltip(), event.getMouseX(), event.getMouseY(), screen.width, screen.height);
         }

      }
   }

   @SubscribeEvent
   public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
      if (event.getButton() == 0) {
         Screen mc_ = event.getScreen();
         if (mc_ instanceof InventoryScreen) {
            InventoryScreen screen = (InventoryScreen)mc_;
            if (!bounds(screen).contains(event.getMouseX(), event.getMouseY())) {
               return;
            }

            event.setCanceled(true);
            Minecraft mc = Minecraft.getInstance();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            mc.setScreen(new StatScreen(screen));
            return;
         }
      }

   }

   private static List<Component> tooltip() {
      List<Component> lines = new ArrayList();
      lines.add(Component.translatable("gui.eomcraft_tweaks.level_title", new Object[]{ClientLevelState.level()}).withStyle((s) -> s.withColor(15780231).withBold(true)));
      if (ClientLevelState.maxLevel()) {
         lines.add(Component.translatable("gui.eomcraft_tweaks.level_max").withStyle((s) -> s.withColor(15780231)));
      } else {
         int xp = ClientLevelState.xp();
         int need = ClientLevelState.xpToNext();
         int percent = (int)(ClientLevelState.progress() * 100.0F);
         lines.add(Component.translatable("gui.eomcraft_tweaks.level_xp", new Object[]{xp, need, percent}).withStyle((s) -> s.withColor(14926502)));
         lines.add(Component.translatable("gui.eomcraft_tweaks.level_remaining", new Object[]{need - xp}).withStyle((s) -> s.withColor(10474378)));
         String gate = ClientLevelState.gateEntity();
         if (!gate.isEmpty()) {
            lines.add(Component.translatable("gui.eomcraft_tweaks.level_gate", new Object[]{entityName(gate)}).withStyle((s) -> s.withColor(15038570)));
         }
      }

      lines.add(Component.empty());
      lines.add(Component.translatable("gui.eomcraft_tweaks.level_stats").withStyle((s) -> s.withColor(15780231)));

      for(LevelStat stat : LevelStat.values()) {
         if (ClientLevelState.available(stat)) {
            lines.add(Component.literal(" ").append(statText(stat, ClientLevelState.bonus(stat))));
         }
      }

      lines.add(Component.empty());
      int points = ClientLevelState.points();
      lines.add(Component.translatable("gui.eomcraft_tweaks.level_points", new Object[]{points}).withStyle((s) -> s.withColor(points > 0 ? 10474378 : 10122344)));
      lines.add(Component.translatable("gui.eomcraft_tweaks.level_click").withStyle((s) -> s.withColor(10122344)));
      return lines;
   }

   public static Component statText(LevelStat stat, float bonus) {
      return Component.translatable(stat.langKey, new Object[]{value(stat, bonus)}).withStyle((s) -> s.withColor(color(stat)));
   }

   public static String value(LevelStat stat, float bonus) {
      return stat == LevelStat.SPELL_POWER ? format(bonus * 100.0F) + "%" : format(bonus);
   }

   public static int color(LevelStat stat) {
      int var10000;
      switch (stat) {
         case HEALTH:
            var10000 = 15633020;
            break;
         case ATTACK_DAMAGE:
         case ARROW_DAMAGE:
            var10000 = 8376512;
            break;
         case SPELL_POWER:
            var10000 = 13214440;
            break;
         case MAX_MANA:
            var10000 = 9418992;
            break;
         default:
            throw new IncompatibleClassChangeError();
      }

      return var10000;
   }

   private static Component entityName(String id) {
      return (Component)EntityType.byString(id).map(EntityType::getDescription).orElse(Component.literal(id));
   }

   private static String format(float value) {
      return (new BigDecimal(String.format(Locale.ROOT, "%.2f", value))).stripTrailingZeros().toPlainString();
   }

   @SubscribeEvent
   public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
      ClientLevelState.reset();
   }

   private LevelBadge() {
   }

   private static record Bounds(int x, int y, int width, Component label) {
      boolean contains(double mx, double my) {
         return mx >= (double)this.x && mx < (double)(this.x + this.width) && my >= (double)this.y && my < (double)(this.y + 17);
      }
   }
}

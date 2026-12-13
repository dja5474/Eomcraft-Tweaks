package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.network.ItemSharePackets;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.server.ItemSharing;
import com.mojang.datafixers.util.Either;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   value = {Dist.CLIENT}
)
public final class ItemSharingClient {
   private static String token;
   private static Boolean tooltipOverhaul;

   @SubscribeEvent
   public static void onKey(ScreenEvent.KeyPressed.Pre event) {
      Screen mc_ = event.getScreen();
      if (mc_ instanceof AbstractContainerScreen<?> screen) {
         if (ItemSharing.enabled()) {
            Minecraft mc = Minecraft.getInstance();
            if (Screen.hasShiftDown() && mc.options.keyChat.matches(event.getKeyCode(), event.getScanCode())) {
               for(GuiEventListener child : screen.children()) {
                  if (child instanceof EditBox) {
                     EditBox box = (EditBox)child;
                     if (box.isFocused()) {
                        return;
                     }
                  }
               }

               Slot slot = screen.getSlotUnderMouse();
               if (slot != null && slot.hasItem() && screen.getMenu().getCarried().isEmpty()) {
                  ItemStack stack = slot.getItem().copy();
                  String name = "[" + stack.getHoverName().getString() + "]";
                  ParryNetwork.sendToServer(new ItemSharePackets.Share(screen.getMenu().containerId, slot.index, stack));
                  token = name;
                  mc.tell(() -> mc.setScreen(new ChatScreen(name)));
                  event.setCanceled(true);
                  return;
               }

               return;
            }

            return;
         }
      }

   }

   @SubscribeEvent
   public static void onSend(ClientChatEvent event) {
      if (token != null) {
         String message = event.getMessage();
         int start = message.indexOf(token);
         if (start >= 0) {
            ParryNetwork.sendToServer(new ItemSharePackets.Range(start, start + token.length()));
         }

         token = null;
      }
   }

   @SubscribeEvent
   public static void onChatClosed(ScreenEvent.Closing event) {
      if (event.getScreen() instanceof ChatScreen) {
         token = null;
      }

   }

   @SubscribeEvent
   public static void onTooltip(RenderTooltipEvent.GatherComponents event) {
      if (Minecraft.getInstance().screen instanceof ChatScreen && !event.getItemStack().isEmpty()) {
         if (tooltipOverhaul == null) {
            tooltipOverhaul = ModList.get().isLoaded("tooltipoverhaul");
         }

         if (!tooltipOverhaul) {
            List<Either<FormattedText, TooltipComponent>> elements = event.getTooltipElements();
            if (!elements.isEmpty()) {
               elements.get(0).left().ifPresent((title) -> elements.set(0, Either.right(new ItemSharingClient.IconTitle(event.getItemStack(), title))));
            }
         }
      }
   }

   private ItemSharingClient() {
   }

   public static record IconTitle(ItemStack stack, FormattedText title) implements TooltipComponent {
   }

   public static final class IconTitleClient implements ClientTooltipComponent {
      private final ItemStack stack;
      private final FormattedCharSequence title;

      public IconTitleClient(ItemSharingClient.IconTitle data) {
         this.stack = data.stack();
         this.title = Language.getInstance().getVisualOrder(data.title());
      }

      public int getHeight() {
         return 20;
      }

      public int getWidth(Font font) {
         return 20 + font.width(this.title);
      }

      public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource buffers) {
         font.drawInBatch(this.title, (float)(x + 20), (float)(y + 5), -1, true, matrix, buffers, DisplayMode.NORMAL, 0, 15728880);
      }

      public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
         graphics.renderItem(this.stack, x, y);
      }
   }

   @EventBusSubscriber(
      modid = "eomcraft_tweaks",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      @SubscribeEvent
      public static void onRegisterTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
         event.register(ItemSharingClient.IconTitle.class, ItemSharingClient.IconTitleClient::new);
      }
   }
}

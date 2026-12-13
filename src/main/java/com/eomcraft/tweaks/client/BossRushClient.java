package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.bossrush.BossRush;
import com.eomcraft.tweaks.bossrush.BossRushState;
import com.eomcraft.tweaks.network.BossRushPackets;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "eomcraft_tweaks",
   value = {Dist.CLIENT}
)
public final class BossRushClient {
   private static final int HUD_HEIGHT = 21;
   private static final ResourceLocation CLOCK = EomcraftTweaks.id("textures/gui/bossrush_timer.png");
   private static final int CLOCK_FRAMES = 8;
   private static final int CLOCK_FRAME_TICKS = 5;
   private static final int CLOCK_START_FRAME = 1;
   private static int clockTicks;
   private static BossRushState state = BossRushState.NONE;
   private static int remaining;
   private static int rest;
   private static int bossIndex;
   private static int bossCount;
   private static final ResourceLocation MUSIC = new ResourceLocation("cataclysm", "enderguardian_music_1");
   private static boolean musicWanted;
   private static BossRushClient.Music music;

   private static boolean inArena() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.level != null && mc.level.dimension() == BossRush.ARENA;
   }

   private static void tickMusic(Minecraft mc) {
      if (musicWanted && (state == BossRushState.NONE || !inArena())) {
         musicWanted = false;
      }

      if (!musicWanted) {
         music = null;
      } else if (music == null || !mc.getSoundManager().isActive(music)) {
         if (ForgeRegistries.SOUND_EVENTS.containsKey(MUSIC)) {
            if (!(mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0.0F) && !(mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0.0F)) {
               mc.getMusicManager().stopPlaying();
               music = new BossRushClient.Music(SoundEvent.createVariableRangeEvent(MUSIC));
               mc.getSoundManager().play(music);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlaySound(PlaySoundEvent event) {
      SoundInstance sound = event.getSound();
      if (musicWanted && sound != null && sound != music && sound.getSource() == SoundSource.MUSIC) {
         event.setSound((SoundInstance)null);
      }

   }

   public static void onSync(BossRushPackets.Sync p) {
      state = BossRushState.byId(p.state());
      if (state == BossRushState.NONE) {
         clockTicks = 0;
      }

      if (state == BossRushState.FIGHTING) {
         musicWanted = true;
      }

      remaining = p.remainingTicks();
      rest = p.restTicks();
      bossIndex = p.bossIndex();
      bossCount = p.bossCount();
   }

   private static boolean active() {
      return state != BossRushState.NONE && Minecraft.getInstance().player != null;
   }

   @SubscribeEvent
   public static void onClientTick(TickEvent.ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         tickMusic(mc);
         if (!mc.isPaused()) {
            if (state == BossRushState.FIGHTING && remaining > 0) {
               --remaining;
               ++clockTicks;
            }

            if ((state == BossRushState.REST || state == BossRushState.SUMMONING) && rest > 0) {
               --rest;
            }

         }
      }
   }

   @SubscribeEvent
   public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
      state = BossRushState.NONE;
      musicWanted = false;
   }

   @SubscribeEvent
   public static void onOverlayPre(RenderGuiOverlayEvent.Pre event) {
      if (active() && event.getOverlay().id().equals(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id())) {
         event.getGuiGraphics().pose().pushPose();
         event.getGuiGraphics().pose().translate(0.0F, 21.0F, 0.0F);
      }

   }

   @SubscribeEvent
   public static void onOverlayPost(RenderGuiOverlayEvent.Post event) {
      if (active() && event.getOverlay().id().equals(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id())) {
         event.getGuiGraphics().pose().popPose();
      }

   }

   private static String clock(int ticks) {
      int seconds = Math.max(0, (ticks + 19) / 20);
      return String.format("%02d:%02d", seconds / 60, seconds % 60);
   }

   private BossRushClient() {
   }

   static final class Hud implements IGuiOverlay {
      public void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
         Minecraft mc = Minecraft.getInstance();
         if (BossRushClient.active() && !mc.options.hideGui) {
            String time = BossRushClient.clock(BossRushClient.remaining);
            MutableComponent var10000;
            switch (BossRushClient.state) {
               case ENTERING:
                  var10000 = Component.translatable("hud.eomcraft_tweaks.bossrush.entering", new Object[]{time});
                  break;
               case SUMMONING:
                  var10000 = Component.translatable("hud.eomcraft_tweaks.bossrush.summoning", new Object[]{time, (BossRushClient.rest + 19) / 20});
                  break;
               case FIGHTING:
                  var10000 = Component.translatable("hud.eomcraft_tweaks.bossrush.fighting", new Object[]{time, BossRushClient.bossIndex, BossRushClient.bossCount});
                  break;
               case REST:
                  var10000 = Component.translatable("hud.eomcraft_tweaks.bossrush.rest", new Object[]{time, (BossRushClient.rest + 19) / 20, BossRushClient.bossIndex, BossRushClient.bossCount});
                  break;
               case CLEAR:
                  var10000 = Component.translatable("hud.eomcraft_tweaks.bossrush.clear", new Object[]{time});
                  break;
               case FAILED:
                  var10000 = Component.translatable("hud.eomcraft_tweaks.bossrush.failed");
                  break;
               default:
                  var10000 = Component.empty();
            }

            Component text = var10000;
            int var15;
            switch (BossRushClient.state) {
               case SUMMONING:
                  var15 = 16733525;
                  break;
               case FIGHTING:
                  var15 = BossRushClient.remaining <= 1200 ? 16733525 : 16777215;
                  break;
               case REST:
               default:
                  var15 = 11184810;
                  break;
               case CLEAR:
                  var15 = 16755200;
                  break;
               case FAILED:
                  var15 = 16733525;
            }

            int color = var15;
            Font font = mc.font;
            int w = 19 + font.width(text);
            int x = (width - w) / 2;
            int top = 2;
            g.fill(x - 4, top, x + w + 4, top + 18, -1879048192);
            int frame = (1 + BossRushClient.clockTicks / 5) % 8;
            RenderSystem.enableBlend();
            g.blit(BossRushClient.CLOCK, x, top + 1, 0.0F, (float)(frame * 16), 16, 16, 16, 128);
            RenderSystem.disableBlend();
            g.drawString(font, text, x + 19, top + 5, color, true);
         }
      }
   }

   static final class Music extends AbstractTickableSoundInstance {
      Music(SoundEvent sound) {
         super(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
         this.looping = true;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.x = this.y = this.z = 0.0D;
      }

      public void tick() {
         if (!BossRushClient.musicWanted) {
            this.stop();
         }

      }
   }

   @EventBusSubscriber(
      modid = "eomcraft_tweaks",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      @SubscribeEvent
      public static void onOverlays(RegisterGuiOverlaysEvent event) {
         event.registerAboveAll("bossrush_timer", new BossRushClient.Hud());
      }
   }
}

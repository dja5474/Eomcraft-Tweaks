package com.eomcraft.tweaks;

import com.eomcraft.tweaks.bossrush.BossOrder;
import com.eomcraft.tweaks.compat.BossDamageCaps;
import com.eomcraft.tweaks.compat.LightningCoreCompat;
import com.eomcraft.tweaks.compat.SimplySwordsImplicits;
import com.eomcraft.tweaks.compat.SpellCritCompat;
import com.eomcraft.tweaks.compat.SpellEngineCompat;
import com.eomcraft.tweaks.level.LevelConfig;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.party.PartyServer;
import com.eomcraft.tweaks.refine.NaturalGrades;
import com.eomcraft.tweaks.refine.RefineStats;
import com.eomcraft.tweaks.refine.Refining;
import com.eomcraft.tweaks.server.RegisteredHealth;
import com.eomcraft.tweaks.title.TitleServer;
import com.eomcraft.tweaks.worldgen.AvoidingRandomSpread;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("eomcraft_tweaks")
public class EomcraftTweaks {
   public static final String MOD_ID = "eomcraft_tweaks";

   public EomcraftTweaks() {
      ModLoadingContext.get().registerConfig(Type.COMMON, ParryConfig.SPEC);
      ModLoadingContext.get().registerConfig(Type.COMMON, LevelConfig.SPEC, "eomcraft_tweaks-levels.toml");
      IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
      ModAttributes.ATTRIBUTES.register(modBus);
      modBus.addListener(ModAttributes::onEntityAttributes);
      modBus.addListener(RegisteredHealth::onAttributeModification);
      ParryParticles.PARTICLES.register(modBus);
      ParrySounds.SOUNDS.register(modBus);
      ParryItems.ITEMS.register(modBus);
      ParryItems.TABS.register(modBus);
      ParryMenus.MENUS.register(modBus);
      NaturalGrades.LOOT_MODIFIERS.register(modBus);
      AvoidingRandomSpread.PLACEMENTS.register(modBus);
      modBus.addListener((ModConfigEvent e) -> {
         Refining.clearCache();
         RefineStats.clearCache();
         BossOrder.invalidate();
      });
      modBus.addListener(ParryItems::onCreativeTab);
      modBus.addListener(this::commonSetup);
      modBus.addListener((FMLLoadCompleteEvent e) -> BossDamageCaps.apply());
      modBus.addListener(SimplySwordsImplicits::onCommonSetup);
      PartyServer.registerEvents();
      SpellCritCompat.register();
      LightningCoreCompat.register();
   }

   private void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(() -> {
         ParryNetwork.register();
         TitleServer.init();
         RefineStats.registerManaHook();
         if (ModList.get().isLoaded("spell_engine")) {
            SpellEngineCompat.init();
         }

      });
   }

   public static ResourceLocation id(String path) {
      return new ResourceLocation("eomcraft_tweaks", path);
   }
}

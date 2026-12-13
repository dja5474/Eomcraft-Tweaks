package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.ParryMenus;
import com.eomcraft.tweaks.ParryParticles;
import com.eomcraft.tweaks.client.particle.ParryFlashMainParticle;
import com.eomcraft.tweaks.client.particle.ParryFlashParticle;
import com.eomcraft.tweaks.client.particle.ParrySparkParticle;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping PARRY_KEY = new KeyMapping(
        "key.eomcraft_tweaks.parry", KeyConflictContext.IN_GAME, Type.KEYSYM, 82, "key.categories.eomcraft_tweaks"
    );
    public static final KeyMapping ROLL_KEY = new KeyMapping(
        "key.eomcraft_tweaks.roll", KeyConflictContext.IN_GAME, Type.KEYSYM, 342, "key.categories.eomcraft_tweaks"
    );
    public static final KeyMapping PARTY_KEY = new KeyMapping(
        "key.eomcraft_tweaks.party", KeyConflictContext.IN_GAME, Type.KEYSYM, 80, "key.categories.eomcraft_tweaks"
    );

    public static final KeyMapping PETS_KEY = new KeyMapping(
        "key.eomcraft_tweaks.pets", KeyConflictContext.IN_GAME, Type.KEYSYM, 75, "key.categories.eomcraft_tweaks"
    );

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ParryAnimations.registerLayer();
            RollClient.registerLayer();
            WeaponSlashClient.register();
            MenuScreens.register((MenuType)ParryMenus.REFINE.get(), RefineScreen::new);
        });
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(PARRY_KEY);
        event.register(PARTY_KEY);
        event.register(ROLL_KEY);
        event.register(PETS_KEY);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "parry_cooldown", new ParryHud());
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "roll_cooldown", new RollHud());
        event.registerBelowAll("parry_screen_flash", new ParryScreenFlash());
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet((ParticleType)ParryParticles.SPARK.get(), ParrySparkParticle.Provider::new);
        event.registerSpriteSet((ParticleType)ParryParticles.FLASH.get(), ParryFlashParticle.Provider::new);
        event.registerSpriteSet((ParticleType)ParryParticles.FLASH_MAIN.get(), ParryFlashMainParticle.Provider::new);
    }

    private ClientSetup() {
    }
}

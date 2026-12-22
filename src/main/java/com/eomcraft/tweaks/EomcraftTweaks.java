package com.eomcraft.tweaks;

import com.eomcraft.tweaks.compat.CritDisplayCompat;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(EomcraftTweaks.MOD_ID)
public class EomcraftTweaks {
    public static final String MOD_ID = "eomcraft_tweaks";

    public EomcraftTweaks(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, ParryConfig.SPEC);
        CritDisplayCompat.registerSpellCrits();
    }
}

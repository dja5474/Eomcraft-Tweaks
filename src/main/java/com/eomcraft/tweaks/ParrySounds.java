package com.eomcraft.tweaks;

import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ParrySounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "eomcraft_tweaks");
    public static final RegistryObject<SoundEvent> PARRY_SUCCESS = SOUNDS.register(
        "parry_success", () -> SoundEvent.createVariableRangeEvent(EomcraftTweaks.id("parry_success"))
    );
    public static final RegistryObject<SoundEvent> PARRY_READY = SOUNDS.register(
        "parry_ready", () -> SoundEvent.createVariableRangeEvent(EomcraftTweaks.id("parry_ready"))
    );

    private ParrySounds() {
    }
}

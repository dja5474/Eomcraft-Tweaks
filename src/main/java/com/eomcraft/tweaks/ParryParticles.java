package com.eomcraft.tweaks;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ParryParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, "eomcraft_tweaks");
    public static final RegistryObject<SimpleParticleType> SPARK = PARTICLES.register("parry_spark", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> FLASH = PARTICLES.register("parry_flash", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> FLASH_MAIN = PARTICLES.register("parry_flash_main", () -> new SimpleParticleType(true));

    private ParryParticles() {
    }
}

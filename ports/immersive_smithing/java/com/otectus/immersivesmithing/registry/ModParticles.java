package com.otectus.immersivesmithing.registry;

import com.otectus.immersivesmithing.ImmersiveSmithing;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import com.otectus.immersivesmithing.port.DeferredRegister;
import com.otectus.immersivesmithing.port.ForgeRegistries;
import com.otectus.immersivesmithing.port.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ImmersiveSmithing.MOD_ID);

    public static final RegistryObject<SimpleParticleType> SPARK = PARTICLES.register("spark", net.fabricmc.fabric.api.particle.v1.FabricParticleTypes::simple);

    private ModParticles() {}
}

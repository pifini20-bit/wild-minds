package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.fml.ModLoader;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.minecraft.client.particle.ParticleResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's ParticleResources patch: mods add particle providers after vanilla's. */
@Mixin(ParticleResources.class)
public abstract class ParticleResourcesMixin {
    @Inject(method = "registerProviders", at = @At("TAIL"))
    private void neoport$particles(CallbackInfo ci) {
        ModLoader.postModEvent(c -> new RegisterParticleProvidersEvent((ParticleResources) (Object) this));
    }
}

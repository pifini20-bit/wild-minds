package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.fml.ModLoader;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's FluidStateModelSet patch: mods' fluid models are baked with water's and lava's. */
@Mixin(FluidStateModelSet.class)
public abstract class FluidStateModelSetMixin {
    @Inject(method = "bake", at = @At("RETURN"), cancellable = true)
    private static void neoport$modFluids(MaterialBaker materials, CallbackInfoReturnable<Map<Fluid, FluidModel>> cir) {
        Map<Fluid, FluidModel> models = new HashMap<>(cir.getReturnValue());
        ModLoader.postModEvent(c -> new RegisterFluidModelsEvent(models, materials));
        cir.setReturnValue(Map.copyOf(models));
    }
}

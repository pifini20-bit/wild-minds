package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.compat.client.SkullModels;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.world.level.block.SkullBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's SkullBlockRenderer patch: modded skull types get the models registered for them. */
@Mixin(SkullBlockRenderer.class)
public abstract class SkullBlockRendererMixin {
    @Inject(method = "createModel", at = @At("RETURN"), cancellable = true)
    private static void neoport$moddedSkull(EntityModelSet modelSet, SkullBlock.Type type, CallbackInfoReturnable<SkullModelBase> cir) {
        if (cir.getReturnValue() == null) {
            var factory = SkullModels.MODELS.get(type);
            if (factory != null) cir.setReturnValue(factory.apply(modelSet));
        }
    }
}

package com.wildminds.port.neoforged.compat.client;

import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.sprite.TextureSlots;

/** 26.1's SimpleModelWrapper#bake(ModelBaker, ResolvedModel, ModelState) (26.2 bakes by model id only). */
public final class Models {
    public static BlockStateModelPart bake(ModelBaker baker, ResolvedModel model, ModelState state) {
        TextureSlots slots = model.getTopTextureSlots();
        return new SimpleModelWrapper(model.bakeTopGeometry(slots, baker, state), model.getTopAmbientOcclusion(), model.resolveParticleMaterial(slots, baker));
    }

    private Models() {}
}

package com.wildminds.liveengine.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   targets = {"net.minecraft.client.renderer.OutlineBufferSource$EntityOutlineGenerator"}
)
public interface OutlineGeneratorAccessor {
   @Accessor("delegate")
   VertexConsumer liberanimalium$delegate();
}

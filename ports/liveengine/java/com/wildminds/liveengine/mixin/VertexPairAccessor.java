package com.wildminds.liveengine.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   targets = {"com.mojang.blaze3d.vertex.VertexMultiConsumer$Double"}
)
public interface VertexPairAccessor {
   @Accessor("first")
   VertexConsumer liberanimalium$first();

   @Accessor("second")
   VertexConsumer liberanimalium$second();
}

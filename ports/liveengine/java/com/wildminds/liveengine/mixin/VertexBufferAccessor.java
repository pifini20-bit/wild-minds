package com.wildminds.liveengine.mixin;

import com.mojang.blaze3d.vertex.VertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({VertexBuffer.class})
public interface VertexBufferAccessor {
   @Accessor("vertexBufferId")
   int liberanimalium$vertexBufferId();

   @Accessor("indexCount")
   void liberanimalium$setIndexCount(int var1);
}

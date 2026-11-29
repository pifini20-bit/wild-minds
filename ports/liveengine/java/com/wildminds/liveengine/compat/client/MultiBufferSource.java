package com.wildminds.liveengine.compat.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * 1.20.1's buffer source, which the engine's renderers draw into (26.2 has none: geometry is submitted). The engine's
 * renderers get a {@link RecordedBuffers} that keeps what they draw and submits it once they are done.
 */
@FunctionalInterface
public interface MultiBufferSource {
   VertexConsumer getBuffer(RenderType type);
}

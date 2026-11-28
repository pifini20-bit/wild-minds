package com.otectus.immersivesmithing.port.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/** 1.20.1's MultiBufferSource, kept for the ported renderers; {@link LegacyBuffers} records into the 26.2 submit pipeline. */
public interface MultiBufferSource {
    VertexConsumer getBuffer(RenderType type);
}

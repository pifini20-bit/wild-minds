package com.wildminds.port.neoforged.compat.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/** 1.20.1's MultiBufferSource, kept for the ported NeoForge renderers; {@link LegacyBuffers} records into the 26.2 submit pipeline. */
public interface MultiBufferSource {
    VertexConsumer getBuffer(RenderType type);

    /** A source that is drawn in one go ({@code endBatch}); the port's buffers are flushed to the submit collector instead. */
    interface BufferSource extends MultiBufferSource {
        default void endBatch() {
        }
    }
}

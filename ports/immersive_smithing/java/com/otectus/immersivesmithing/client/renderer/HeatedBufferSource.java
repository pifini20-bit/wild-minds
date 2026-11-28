package com.otectus.immersivesmithing.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.otectus.immersivesmithing.port.client.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Warms a shaped item's existing render passes without assuming a vanilla model or replacing its textures. */
final class HeatedBufferSource implements MultiBufferSource {
    private final MultiBufferSource source;
    HeatedBufferSource(MultiBufferSource source) { this.source = source; }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new WarmVertex(source.getBuffer(type));
    }

    private record WarmVertex(VertexConsumer delegate) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { delegate.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { delegate.setColor(r, Math.round(g * 0.62F), Math.round(b * 0.28F), a); return this; }
        @Override public VertexConsumer setColor(int argb) {
            return setColor((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, argb >>> 24);
        }
        @Override public VertexConsumer setUv(float u, float v) { delegate.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { delegate.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { delegate.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { delegate.setNormal(x, y, z); return this; }
        @Override public VertexConsumer setLineWidth(float width) { delegate.setLineWidth(width); return this; }
    }
}

package com.wildminds.port.neoforged.compat.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Vanilla's VertexMultiConsumer (removed in 26.2): one consumer writing every vertex to several. */
public final class VertexMultiConsumer {
    public static VertexConsumer create(VertexConsumer first, VertexConsumer second) {
        return new Double(first, second);
    }

    private record Double(VertexConsumer a, VertexConsumer b) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { a.addVertex(x, y, z); b.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int bl, int al) { a.setColor(r, g, bl, al); b.setColor(r, g, bl, al); return this; }
        @Override public VertexConsumer setColor(int argb) { a.setColor(argb); b.setColor(argb); return this; }
        @Override public VertexConsumer setUv(float u, float v) { a.setUv(u, v); b.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { a.setUv1(u, v); b.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { a.setUv2(u, v); b.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { a.setNormal(x, y, z); b.setNormal(x, y, z); return this; }
        @Override public VertexConsumer setLineWidth(float width) { a.setLineWidth(width); b.setLineWidth(width); return this; }
    }

    private VertexMultiConsumer() {}
}

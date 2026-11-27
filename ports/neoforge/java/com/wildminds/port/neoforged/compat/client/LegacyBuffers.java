package com.wildminds.port.neoforged.compat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immediate-mode drawing for the ported NeoForge renderers on 26.2's retained pipeline: vertices written to {@link #getBuffer} (already
 * transformed by the caller's pose, as 1.20.1 code does) are recorded per render type, then submitted as custom geometry.
 */
public final class LegacyBuffers implements MultiBufferSource {
    private final Map<RenderType, Recorder> byType = new LinkedHashMap<>();

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return this.byType.computeIfAbsent(type, t -> new Recorder());
    }

    /** Submits everything recorded, in the order the render types were first asked for. */
    public void flush(SubmitNodeCollector collector) {
        for (Map.Entry<RenderType, Recorder> e : this.byType.entrySet()) {
            Recorder r = e.getValue();
            if (r.count == 0) continue;
            collector.submitCustomGeometry(new PoseStack(), e.getKey(), (pose, buffer) -> r.replay(buffer));
        }
        this.byType.clear();
    }

    /** One render type's vertices: position, colour, uv, overlay, light and normal each. */
    static final class Recorder implements VertexConsumer {
        private final FloatArrayList floats = new FloatArrayList();
        private final IntArrayList ints = new IntArrayList();
        int count;
        private int base = -1;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.base = this.count++;
            this.floats.add(x);
            this.floats.add(y);
            this.floats.add(z);
            this.floats.add(0F);
            this.floats.add(0F);
            this.floats.add(0F);
            this.floats.add(1F);
            this.floats.add(0F);
            this.ints.add(0xFFFFFFFF);
            this.ints.add(0);
            this.ints.add(0);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor((a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255));
        }

        @Override
        public VertexConsumer setColor(int argb) {
            if (this.base >= 0) this.ints.set(this.base * 3, argb);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (this.base >= 0) {
                this.floats.set(this.base * 8 + 3, u);
                this.floats.set(this.base * 8 + 4, v);
            }
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            if (this.base >= 0) this.ints.set(this.base * 3 + 1, (v & 0xFFFF) << 16 | (u & 0xFFFF));
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (this.base >= 0) this.ints.set(this.base * 3 + 2, (v & 0xFFFF) << 16 | (u & 0xFFFF));
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (this.base >= 0) {
                this.floats.set(this.base * 8 + 5, x);
                this.floats.set(this.base * 8 + 6, y);
                this.floats.set(this.base * 8 + 7, z);
            }
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }

        void replay(VertexConsumer out) {
            for (int i = 0; i < this.count; i++) {
                int f = i * 8, n = i * 3;
                int overlay = this.ints.getInt(n + 1), light = this.ints.getInt(n + 2);
                out.addVertex(this.floats.getFloat(f), this.floats.getFloat(f + 1), this.floats.getFloat(f + 2))
                        .setColor(this.ints.getInt(n))
                        .setUv(this.floats.getFloat(f + 3), this.floats.getFloat(f + 4))
                        .setUv1(overlay & 0xFFFF, overlay >>> 16)
                        .setUv2(light & 0xFFFF, light >>> 16)
                        .setNormal(this.floats.getFloat(f + 5), this.floats.getFloat(f + 6), this.floats.getFloat(f + 7));
            }
        }
    }
}

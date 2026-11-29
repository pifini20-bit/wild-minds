package com.wildminds.liveengine.compat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Vertices drawn the 1.20.1 way (already transformed by the drawer's pose), kept per render type, then submitted to
 * 26.2's collector as custom geometry, each type once, replayed as they were drawn.
 */
public final class RecordedBuffers implements MultiBufferSource {
   private final Map<RenderType, Recorder> byType = new LinkedHashMap<>();
   private final java.util.List<java.util.function.BiConsumer<SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState>> later =
      new java.util.ArrayList<>();
   private net.minecraft.client.renderer.state.level.CameraRenderState camera;

   /**
    * Something 26.2 only draws by submitting (an item, another entity), with the pose it is drawn at now: run when this
    * is submitted.
    */
   public static void submitLater(MultiBufferSource buffers, PoseStack at, Job job) {
      if (buffers instanceof RecordedBuffers recorded) {
         PoseStack copy = new PoseStack();
         copy.last().pose().set(at.last().pose());
         copy.last().normal().set(at.last().normal());
         recorded.later.add((collector, camera) -> job.submit(copy, collector, camera));
      }
   }

   @FunctionalInterface
   public interface Job {
      void submit(PoseStack pose, SubmitNodeCollector collector, net.minecraft.client.renderer.state.level.CameraRenderState camera);
   }

   @Override
   public VertexConsumer getBuffer(RenderType type) {
      return this.byType.computeIfAbsent(type, t -> new Recorder());
   }

   /** Submits what was drawn (and forgets it). */
   public void submit(SubmitNodeCollector collector, net.minecraft.client.renderer.state.level.CameraRenderState camera) {
      for (var job : this.later) {
         job.accept(collector, camera);
      }
      this.later.clear();
      if (this.byType.isEmpty()) {
         return;
      }
      PoseStack identity = new PoseStack();
      for (Map.Entry<RenderType, Recorder> e : this.byType.entrySet()) {
         Recorder r = e.getValue();
         if (r.count > 0) {
            collector.submitCustomGeometry(identity, e.getKey(), (pose, buffer) -> r.replay(buffer));
         }
      }
      this.byType.clear();
   }

   /** One vertex = position, colour, uv, overlay, light, normal (and line width), as floats/ints in two arrays. */
   static final class Recorder implements VertexConsumer {
      private float[] floats = new float[64 * 9];
      private int[] ints = new int[64 * 4];
      int count;
      private int at = -1;

      private void grow() {
         if ((this.count + 1) * 9 > this.floats.length) {
            this.floats = java.util.Arrays.copyOf(this.floats, this.floats.length * 2);
            this.ints = java.util.Arrays.copyOf(this.ints, this.ints.length * 2);
         }
      }

      @Override
      public VertexConsumer addVertex(float x, float y, float z) {
         this.grow();
         this.at = this.count++;
         int f = this.at * 9;
         int i = this.at * 4;
         this.floats[f] = x;
         this.floats[f + 1] = y;
         this.floats[f + 2] = z;
         this.floats[f + 3] = 0.0F;
         this.floats[f + 4] = 0.0F;
         this.floats[f + 5] = 0.0F;
         this.floats[f + 6] = 1.0F;
         this.floats[f + 7] = 0.0F;
         this.floats[f + 8] = 1.0F;
         this.ints[i] = -1;
         this.ints[i + 1] = 0;
         this.ints[i + 2] = 0xF000F0;
         this.ints[i + 3] = 0;
         return this;
      }

      @Override
      public VertexConsumer setColor(int r, int g, int b, int a) {
         this.ints[this.at * 4] = (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
         return this;
      }

      @Override
      public VertexConsumer setColor(int argb) {
         this.ints[this.at * 4] = argb;
         return this;
      }

      @Override
      public VertexConsumer setUv(float u, float v) {
         this.floats[this.at * 9 + 3] = u;
         this.floats[this.at * 9 + 4] = v;
         return this;
      }

      @Override
      public VertexConsumer setUv1(int u, int v) {
         this.ints[this.at * 4 + 1] = (v & 0xFFFF) << 16 | (u & 0xFFFF);
         return this;
      }

      @Override
      public VertexConsumer setUv2(int u, int v) {
         this.ints[this.at * 4 + 2] = (v & 0xFFFF) << 16 | (u & 0xFFFF);
         return this;
      }

      @Override
      public VertexConsumer setNormal(float x, float y, float z) {
         this.floats[this.at * 9 + 5] = x;
         this.floats[this.at * 9 + 6] = y;
         this.floats[this.at * 9 + 7] = z;
         return this;
      }

      @Override
      public VertexConsumer setLineWidth(float width) {
         this.floats[this.at * 9 + 8] = width;
         this.ints[this.at * 4 + 3] = 1;
         return this;
      }

      void replay(VertexConsumer out) {
         for (int v = 0; v < this.count; v++) {
            int f = v * 9;
            int i = v * 4;
            out.addVertex(this.floats[f], this.floats[f + 1], this.floats[f + 2])
               .setColor(this.ints[i])
               .setUv(this.floats[f + 3], this.floats[f + 4])
               .setOverlay(this.ints[i + 1])
               .setLight(this.ints[i + 2])
               .setNormal(this.floats[f + 5], this.floats[f + 6], this.floats[f + 7]);
            if (this.ints[i + 3] != 0) {
               out.setLineWidth(this.floats[f + 8]);
            }
         }
      }
   }
}

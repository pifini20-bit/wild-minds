package com.wildminds.liveengine.render.gpu;

import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import com.wildminds.liveengine.compat.Meshes;
import com.wildminds.liveengine.mixin.VertexBufferAccessor;
import com.wildminds.liveengine.util.PerfClock;

final class FeedbackOutputs<K> {
   private final Map<K, FeedbackOutputs.Slots> byKey = new IdentityHashMap<>();
   private final ToIntFunction<K> vertices;

   FeedbackOutputs(ToIntFunction<K> vertices) {
      this.vertices = vertices;
   }

   FeedbackOutputs.Output take(K key) {
      FeedbackOutputs.Slots slots = this.byKey.computeIfAbsent(key, k -> new FeedbackOutputs.Slots());
      int frame = PerfClock.frameId();
      if (frame != slots.frame) {
         slots.frame = frame;
         slots.used = 0;
      }

      int at = FaunaShaders.hasFeedbackBarrier() ? 0 : slots.used++;

      while (slots.outputs.size() <= at) {
         slots.outputs.add(create(this.vertices.applyAsInt(key)));
      }

      return slots.outputs.get(at);
   }

   void release() {
      for (FeedbackOutputs.Slots slots : this.byKey.values()) {
         for (FeedbackOutputs.Output out : slots.outputs) {
            out.close();
         }
      }

      this.byKey.clear();
   }

   private static FeedbackOutputs.Output create(int vertices) {
      Meshes.Vertices zeros = new Meshes.Vertices(IrisEntityFormat.FORMAT, vertices);

      for (int v = 0; v < vertices; v++) {
         for (int e = 0; e < IrisEntityFormat.VARYINGS.length; e++) {
            zeros.nextElement();
         }

         zeros.nextVertex();
      }

      VertexBuffer buffer = new VertexBuffer(Usage.DYNAMIC);
      buffer.bind();
      Meshes.upload(buffer, Mode.QUADS, zeros);
      VertexBuffer.unbind();
      return new FeedbackOutputs.Output(buffer, ((VertexBufferAccessor)buffer).liberanimalium$vertexBufferId(), vertices);
   }

   static final class Output implements AutoCloseable {
      final VertexBuffer buffer;
      final int vbo;
      final int vertices;

      Output(VertexBuffer buffer, int vbo, int vertices) {
         this.buffer = buffer;
         this.vbo = vbo;
         this.vertices = vertices;
      }

      @Override
      public void close() {
         this.buffer.close();
      }
   }

   private static final class Slots {
      final List<FeedbackOutputs.Output> outputs = new ArrayList<>();
      int frame = Integer.MIN_VALUE;
      int used;
   }
}

package com.wildminds.liveengine.render.gpu;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.opengl.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.compat.ClientFrame;
import com.wildminds.liveengine.render.BonePalettes;
import com.wildminds.liveengine.render.FaunaRenderTypes;
import com.wildminds.liveengine.util.PerfClock;

public final class ModelBatches {
   public static final PerfClock.Section CLOCK = PerfClock.client("gpu.models");
   private static final int HEADER_ROWS = 2;
   public static final int PROFILES_PER_ROW = 32;
   private static final Map<RenderType, Map<ModelTables, ModelBatches.Batch>> BATCHES = new HashMap<>();
   private static int drawnThisFrame;
   private static int drawnLastFrame;
   private static int instancesThisFrame;
   private static int instancesLastFrame;
   private static int maxRows = -1;
   private static int vao;

   private ModelBatches() {
   }

   static int instanceRows(BonePalettes.Frame frame, Model model) {
      return frame.pose().length + frame.helpers().length + profileRows(model);
   }

   static int profileRows(Model model) {
      int p = model.profiles().length;
      return (p + 32 - 1) / 32;
   }

   static void pack(BonePalettes.Frame frame, boolean[] draw, boolean[] helperDraw, float[] heights, Model model, float[] out, int firstRow) {
      BonePaletteTexture.pack(frame.pose(), frame.normals(), draw, out, firstRow);
      BonePaletteTexture.pack(frame.helpers(), frame.helperNormals(), helperDraw, out, firstRow + frame.pose().length);
      int base = (firstRow + frame.pose().length + frame.helpers().length) * 32;
      int rows = profileRows(model);

      for (int i = 0; i < rows * 32; i++) {
         out[base + i] = 0.0F;
      }

      for (int p = 0; p < model.profiles().length && heights != null && p < heights.length; p++) {
         out[base + p] = heights[p];
      }
   }

   public static boolean enqueue(
      RenderType type,
      ModelTables tables,
      BonePalettes.Frame frame,
      boolean[] draw,
      boolean[] helperDraw,
      float[] heights,
      Matrix4f modelView,
      Matrix3f rootNormal,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha,
      int layer
   ) {
      ModelBatches.Batch batch = BATCHES.computeIfAbsent(type, t -> new HashMap<>()).computeIfAbsent(tables, t -> new ModelBatches.Batch(type, t));
      int rows = instanceRows(frame, tables.model());
      if (batch.instances > 0 && batch.rowCount + rows + 2 * (batch.instances + 1) > maxRows()) {
         flushOne(batch);
      }

      add(batch, frame, draw, helperDraw, heights, modelView, rootNormal, packedLight, packedOverlay, red, green, blue, alpha, layer);
      instancesThisFrame++;
      return true;
   }

   public static void drawNow(
      RenderType type,
      ModelTables tables,
      BonePalettes.Frame frame,
      boolean[] draw,
      boolean[] helperDraw,
      float[] heights,
      Matrix4f modelView,
      Matrix3f rootNormal,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha,
      int layer
   ) {
      ModelBatches.Batch batch = new ModelBatches.Batch(type, tables);
      add(batch, frame, draw, helperDraw, heights, modelView, rootNormal, packedLight, packedOverlay, red, green, blue, alpha, layer);
      flushOne(batch);
   }

   private static void add(
      ModelBatches.Batch batch,
      BonePalettes.Frame frame,
      boolean[] draw,
      boolean[] helperDraw,
      float[] heights,
      Matrix4f modelView,
      Matrix3f rootNormal,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha,
      int layer
   ) {
      int floatsPerRow = 32;
      int i = batch.instances;
      int rows = instanceRows(frame, batch.tables.model());
      int start = batch.rowCount;
      batch.rows = ensure(batch.rows, (start + rows + 2 * (i + 1)) * floatsPerRow);
      pack(frame, draw, helperDraw, heights, batch.tables.model(), batch.rows, start);
      batch.headers = ensure(batch.headers, (i + 1) * 2 * floatsPerRow);
      float[] hd = batch.headers;
      int h = i * 2 * floatsPerRow;
      modelView.get(hd, h);
      hd[h + 16] = rootNormal.m00();
      hd[h + 17] = rootNormal.m01();
      hd[h + 18] = rootNormal.m02();
      hd[h + 19] = 0.0F;
      hd[h + 20] = rootNormal.m10();
      hd[h + 21] = rootNormal.m11();
      hd[h + 22] = rootNormal.m12();
      hd[h + 23] = 0.0F;
      hd[h + 24] = rootNormal.m20();
      hd[h + 25] = rootNormal.m21();
      hd[h + 26] = rootNormal.m22();
      hd[h + 27] = 0.0F;
      hd[h + 28] = packedLight & 65535;
      hd[h + 29] = packedLight >> 16 & 65535;
      hd[h + 30] = packedOverlay & 65535;
      hd[h + 31] = packedOverlay >> 16 & 65535;
      int h1 = h + floatsPerRow;
      hd[h1] = red;
      hd[h1 + 1] = green;
      hd[h1 + 2] = blue;
      hd[h1 + 3] = alpha;
      hd[h1 + 4] = layer;
      hd[h1 + 5] = start;
      hd[h1 + 6] = start + frame.pose().length + frame.helpers().length;
      hd[h1 + 7] = 0.0F;
      batch.instances = i + 1;
      batch.rowCount = start + rows;
   }

   private static float[] ensure(float[] array, int floats) {
      if (array.length >= floats) {
         return array;
      } else {
         float[] grown = new float[Math.max(floats, array.length * 2)];
         System.arraycopy(array, 0, grown, 0, array.length);
         return grown;
      }
   }

   private static int maxRows() {
      if (maxRows < 0) {
         maxRows = GL11.glGetInteger(3379);
      }

      return maxRows;
   }

   public static void flush() {
      long t = CLOCK.start();

      try {
         for (Map<ModelTables, ModelBatches.Batch> byModel : BATCHES.values()) {
            for (ModelBatches.Batch batch : byModel.values()) {
               if (batch.instances > 0) {
                  flushOne(batch);
               }
            }
         }

         ModelFeedback.flushDeferred();
         drawnLastFrame = drawnThisFrame;
         instancesLastFrame = instancesThisFrame;
         drawnThisFrame = 0;
         instancesThisFrame = 0;
      } finally {
         CLOCK.end(t);
      }
   }

   private static void flushOne(ModelBatches.Batch batch) {
      ShaderInstance shader = batch.kind == FaunaRenderTypes.Kind.HURT ? FaunaShaders.cubesCutout() : FaunaShaders.cubes();
      if (shader == null) {
         batch.instances = 0;
         batch.rowCount = 0;
      } else {
         int floatsPerRow = 32;
         int headerRows = 2 * batch.instances;
         int rows = batch.rowCount + headerRows;
         batch.rows = ensure(batch.rows, rows * floatsPerRow);
         System.arraycopy(batch.headers, 0, batch.rows, batch.rowCount * floatsPerRow, headerRows * floatsPerRow);
         int texture = BonePaletteTexture.uploadRows(batch.rows, rows);
         batch.type.setupRenderState();
         RenderSystem.setShaderTexture(3, texture);

         for (int i = 0; i < 12; i++) {
            shader.setSampler("Sampler" + i, RenderSystem.getShaderTexture(i));
         }

         if (shader.PROJECTION_MATRIX != null) {
            shader.PROJECTION_MATRIX.set(RenderSystem.getProjectionMatrix());
         }

         Uniform viewRotation = shader.getUniform("IViewRotMat");
         if (viewRotation != null) {
            viewRotation.set(ClientFrame.inverseViewRotation());
         }

         if (shader.COLOR_MODULATOR != null) {
            shader.COLOR_MODULATOR.set(RenderSystem.getShaderColor());
         }

         if (shader.FOG_START != null) {
            shader.FOG_START.set(RenderSystem.getShaderFogStart());
         }

         if (shader.FOG_END != null) {
            shader.FOG_END.set(RenderSystem.getShaderFogEnd());
         }

         if (shader.FOG_COLOR != null) {
            shader.FOG_COLOR.set(RenderSystem.getShaderFogColor());
         }

         if (shader.FOG_SHAPE != null) {
            shader.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
         }

         if (shader.TEXTURE_MATRIX != null) {
            shader.TEXTURE_MATRIX.set(RenderSystem.getTextureMatrix());
         }

         if (shader.GAME_TIME != null) {
            shader.GAME_TIME.set(RenderSystem.getShaderGameTime());
         }

         if (shader.SCREEN_SIZE != null) {
            Window window = Minecraft.getInstance().getWindow();
            shader.SCREEN_SIZE.set(window.getWidth(), window.getHeight());
         }

         RenderSystem.setupShaderLights(shader);
         shader.safeGetUniform("HeaderBase").set(batch.rowCount);
         shader.apply();
         int program = shader.getId();
         GL20.glUniform1i(GL20.glGetUniformLocation(program, "CornerTable"), 4);
         GL20.glUniform1i(GL20.glGetUniformLocation(program, "CubeTable"), 5);
         GL20.glUniform1i(GL20.glGetUniformLocation(program, "FaceTable"), 6);
         GL20.glUniform1i(GL20.glGetUniformLocation(program, "ProfileTable"), 7);
         int rangeAt = GL20.glGetUniformLocation(program, "Range");
         int cubeAt = GL20.glGetUniformLocation(program, "CubeBase");
         int spanAt = GL20.glGetUniformLocation(program, "RangeVertices");
         batch.tables.bind();
         if (vao == 0) {
            vao = GL30.glGenVertexArrays();
         }

         GL30.glBindVertexArray(vao);
         Model model = batch.tables.model();

         for (int r = 0; r < 4; r++) {
            int count = model.rangeCount(r);
            if (count != 0) {
               GL20.glUniform1i(rangeAt, r);
               GL20.glUniform1i(cubeAt, model.rangeStart(r));
               int span = count * ModelTables.triangleVertices(r);
               GL20.glUniform1i(spanAt, span);
               GL11.glDrawArrays(4, 0, span * batch.instances);
            }
         }

         VertexBuffer.unbind();
         ModelTables.release();
         shader.clear();
         RenderSystem.setShaderTexture(3, 0);
         batch.type.clearRenderState();
         drawnThisFrame++;
         batch.instances = 0;
         batch.rowCount = 0;
      }
   }

   public static void discard() {
      for (Map<ModelTables, ModelBatches.Batch> byModel : BATCHES.values()) {
         for (ModelBatches.Batch batch : byModel.values()) {
            batch.instances = 0;
            batch.rowCount = 0;
         }
      }

      drawnThisFrame = 0;
      instancesThisFrame = 0;
      ModelFeedback.discardDeferred();
   }

   public static void release() {
      BATCHES.clear();
      if (vao != 0) {
         GL30.glDeleteVertexArrays(vao);
         vao = 0;
      }
   }

   public static int drawsLastFrame() {
      return drawnLastFrame;
   }

   public static int instancesLastFrame() {
      return instancesLastFrame;
   }

   private static final class Batch {
      final RenderType type;
      final FaunaRenderTypes.Kind kind;
      final ModelTables tables;
      float[] rows = new float[0];
      float[] headers = new float[0];
      int instances;
      int rowCount;

      Batch(RenderType type, ModelTables tables) {
         this.type = type;
         this.kind = FaunaRenderTypes.kindOf(type);
         this.tables = tables;
      }
   }
}

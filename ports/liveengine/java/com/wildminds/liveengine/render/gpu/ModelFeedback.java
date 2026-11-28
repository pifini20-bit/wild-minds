package com.wildminds.liveengine.render.gpu;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.compat.Verts;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.BonePalettes;
import com.wildminds.liveengine.util.PerfClock;

public final class ModelFeedback {
   private static final Logger LOGGER = Logs.get();
   public static final PerfClock.Section CLOCK_SKIN = PerfClock.client("gpu.models.feedback.skin");
   public static final PerfClock.Section CLOCK_DRAW = PerfClock.client("gpu.models.feedback.draw");
   private static int program;
   private static String failure;
   private static int uRootPose;
   private static int uRootNormal;
   private static int uVertexColor;
   private static int uLightUV;
   private static int uOverlayUV;
   private static int uEntityInfo;
   private static int uProfileRow;
   private static int uRange;
   private static int uCubeBase;
   private static int vao;
   private static final FeedbackOutputs<ModelTables> OUTPUTS = new FeedbackOutputs<>(ModelTables::quadVertexCount);
   private static final float[] MAT4 = new float[16];
   private static final float[] MAT3 = new float[9];
   private static final List<ModelFeedback.Deferred> DEFERRED = new ArrayList<>();
   private static final int POSITION_AT = 0;
   private static final int UV_AT = 28;
   private static ByteBuffer emitted;

   private ModelFeedback() {
   }

   public static void compile(ResourceProvider provider) {
      release();
      failure = null;

      try {
         String source = read(provider, Identifier.fromNamespaceAndPath("liveengine", "shaders/core/fauna_cubes_feedback.vsh"));
         int shader = GL20.glCreateShader(35633);
         GL20.glShaderSource(shader, source);
         GL20.glCompileShader(shader);
         if (GL20.glGetShaderi(shader, 35713) == 0) {
            String log = GL20.glGetShaderInfoLog(shader, 4096);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("fauna_cubes_feedback.vsh did not compile: " + log);
         }

         int prog = GL20.glCreateProgram();
         GL20.glAttachShader(prog, shader);
         GL30.glTransformFeedbackVaryings(prog, IrisEntityFormat.VARYINGS, 35980);
         GL20.glLinkProgram(prog);
         GL20.glDeleteShader(shader);
         if (GL20.glGetProgrami(prog, 35714) == 0) {
            String log = GL20.glGetProgramInfoLog(prog, 4096);
            GL20.glDeleteProgram(prog);
            throw new IllegalStateException("the model feedback program did not link: " + log);
         }

         program = prog;
         uRootPose = GL20.glGetUniformLocation(prog, "RootPose");
         uRootNormal = GL20.glGetUniformLocation(prog, "RootNormal");
         uVertexColor = GL20.glGetUniformLocation(prog, "VertexColor");
         uLightUV = GL20.glGetUniformLocation(prog, "LightUV");
         uOverlayUV = GL20.glGetUniformLocation(prog, "OverlayUV");
         uEntityInfo = GL20.glGetUniformLocation(prog, "EntityInfo");
         uProfileRow = GL20.glGetUniformLocation(prog, "ProfileRow");
         uRange = GL20.glGetUniformLocation(prog, "Range");
         uCubeBase = GL20.glGetUniformLocation(prog, "CubeBase");
         int previous = GL11.glGetInteger(35725);
         GL20.glUseProgram(prog);
         GL20.glUniform1i(GL20.glGetUniformLocation(prog, "Sampler3"), 3);
         GL20.glUniform1i(GL20.glGetUniformLocation(prog, "CornerTable"), 4);
         GL20.glUniform1i(GL20.glGetUniformLocation(prog, "CubeTable"), 5);
         GL20.glUniform1i(GL20.glGetUniformLocation(prog, "FaceTable"), 6);
         GL20.glUniform1i(GL20.glGetUniformLocation(prog, "ProfileTable"), 7);
         GL20.glUseProgram(previous);
      } catch (Exception var5) {
         failure = String.valueOf(var5.getMessage());
         program = 0;
         LOGGER.error("The compiled models' feedback program would not build; those bodies are not drawn outside the herd's own draw. {}", failure);
      }
   }

   private static String read(ResourceProvider provider, Identifier location) throws Exception {
      Optional<Resource> resource = provider.getResource(location);
      if (resource.isEmpty()) {
         throw new IllegalStateException(location + " is missing");
      } else {
         String var4;
         try (InputStream in = resource.get().open()) {
            var4 = new String(in.readAllBytes(), StandardCharsets.UTF_8);
         }

         return var4;
      }
   }

   public static String unavailableBecause() {
      if (failure != null) {
         return "model feedback program: " + failure;
      } else {
         return program == 0 ? "model feedback program not built yet" : null;
      }
   }

   public static boolean available() {
      return program != 0;
   }

   public static void releaseOutputs() {
      OUTPUTS.release();
   }

   static void drop() {
      release();
   }

   private static void release() {
      releaseOutputs();
      if (program != 0) {
         GL20.glDeleteProgram(program);
         program = 0;
      }
   }

   public static boolean draw(
      ModelTables tables,
      RenderType type,
      Matrix4fc rootPose,
      Matrix3fc rootNormal,
      BonePalettes.Frame frame,
      boolean[] draw,
      boolean[] helperDraw,
      float[] heights,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha,
      boolean mayDefer
   ) {
      if (program == 0) {
         return false;
      } else {
         int count = ModelBatches.instanceRows(frame, tables.model());
         float[] packed = new float[count * 32];
         ModelBatches.pack(frame, draw, helperDraw, heights, tables.model(), packed, 0);
         int profileRow = frame.pose().length + frame.helpers().length;
         if (mayDefer && SpeciesBatches.deferring() && !FaunaShaders.packActive()) {
            DEFERRED.add(
               new ModelFeedback.Deferred(
                  tables,
                  type,
                  new Matrix4f(rootPose),
                  new Matrix3f(rootNormal),
                  new Matrix4f(RenderSystem.getModelViewMatrix()),
                  packed,
                  count,
                  profileRow,
                  packedLight,
                  packedOverlay,
                  red,
                  green,
                  blue,
                  alpha
               )
            );
            return true;
         } else {
            drawNow(
               tables,
               type,
               rootPose,
               rootNormal,
               RenderSystem.getModelViewMatrix(),
               packed,
               count,
               profileRow,
               packedLight,
               packedOverlay,
               red,
               green,
               blue,
               alpha
            );
            return true;
         }
      }
   }

   static void flushDeferred() {
      for (ModelFeedback.Deferred d : DEFERRED) {
         drawNow(
            d.tables(),
            d.type(),
            d.rootPose(),
            d.rootNormal(),
            d.modelView(),
            d.rows(),
            d.count(),
            d.profileRow(),
            d.light(),
            d.overlay(),
            d.red(),
            d.green(),
            d.blue(),
            d.alpha()
         );
      }

      DEFERRED.clear();
   }

   static void discardDeferred() {
      DEFERRED.clear();
   }

   private static void drawNow(
      ModelTables tables,
      RenderType type,
      Matrix4fc rootPose,
      Matrix3fc rootNormal,
      Matrix4fc modelView,
      float[] packed,
      int count,
      int profileRow,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      FeedbackOutputs.Output out = skin(tables, rootPose, rootNormal, packed, count, profileRow, packedLight, packedOverlay, red, green, blue, alpha);
      RenderPasses.drew(FaunaShaders.shadowPass());
      long t1 = CLOCK_DRAW.start();

      try {
         type.setupRenderState();
         ShaderInstance shader = type.isOutline() && FaunaShaders.outline() != null ? FaunaShaders.outline() : RenderSystem.getShader();
         out.buffer.bind();
         out.buffer.drawWithShader(new Matrix4f(modelView), RenderSystem.getProjectionMatrix(), shader);
         VertexBuffer.unbind();
         type.clearRenderState();
      } finally {
         CLOCK_DRAW.end(t1);
      }
   }

   public static boolean emit(
      ModelTables tables,
      Matrix4fc rootPose,
      Matrix3fc rootNormal,
      BonePalettes.Frame frame,
      boolean[] draw,
      boolean[] helperDraw,
      float[] heights,
      VertexConsumer consumer,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      if (program == 0) {
         return false;
      } else {
         int count = ModelBatches.instanceRows(frame, tables.model());
         float[] packed = new float[count * 32];
         ModelBatches.pack(frame, draw, helperDraw, heights, tables.model(), packed, 0);
         int profileRow = frame.pose().length + frame.helpers().length;
         FeedbackOutputs.Output out = skin(tables, rootPose, rootNormal, packed, count, profileRow, 0, 0, red, green, blue, alpha);
         int size = out.vertices * 100;
         if (emitted == null || emitted.capacity() < size) {
            emitted = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
         }

         emitted.clear();
         emitted.limit(size);
         GL15.glBindBuffer(34962, out.vbo);
         GL15.glGetBufferSubData(34962, 0L, emitted);
         GL15.glBindBuffer(34962, 0);
         Matrix4f identity = new Matrix4f();

         for (int v = 0; v < out.vertices; v++) {
            int at = v * 100;
            Verts.posTexColor(
               consumer,
               identity,
               emitted.getFloatOr(at + 0, 0.0F),
               emitted.getFloatOr(at + 0 + 4, 0.0F),
               emitted.getFloatOr(at + 0 + 8, 0.0F),
               emitted.getFloatOr(at + 28, 0.0F),
               emitted.getFloatOr(at + 28 + 4, 0.0F),
               red,
               green,
               blue,
               alpha
            );
         }

         return true;
      }
   }

   static float[] readBack(
      ModelTables tables, Matrix4fc rootPose, Matrix3fc rootNormal, BonePalettes.Frame frame, boolean[] draw, boolean[] helperDraw, float[] heights
   ) {
      if (program == 0) {
         return null;
      } else {
         int count = ModelBatches.instanceRows(frame, tables.model());
         float[] packed = new float[count * 32];
         ModelBatches.pack(frame, draw, helperDraw, heights, tables.model(), packed, 0);
         FeedbackOutputs.Output out = skin(
            tables, rootPose, rootNormal, packed, count, frame.pose().length + frame.helpers().length, 0, 0, 1.0F, 1.0F, 1.0F, 1.0F
         );
         ByteBuffer bytes = ByteBuffer.allocateDirect(out.vertices * 100).order(ByteOrder.nativeOrder());
         GL15.glBindBuffer(34962, out.vbo);
         GL15.glGetBufferSubData(34962, 0L, bytes);
         GL15.glBindBuffer(34962, 0);
         float[] positions = new float[out.vertices * 3];

         for (int v = 0; v < out.vertices; v++) {
            int at = v * 100;
            positions[v * 3] = bytes.getFloatOr(at, 0.0F);
            positions[v * 3 + 1] = bytes.getFloatOr(at + 4, 0.0F);
            positions[v * 3 + 2] = bytes.getFloatOr(at + 8, 0.0F);
         }

         return positions;
      }
   }

   private static FeedbackOutputs.Output skin(
      ModelTables tables,
      Matrix4fc rootPose,
      Matrix3fc rootNormal,
      float[] packed,
      int count,
      int profileRow,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      FeedbackOutputs.Output out = OUTPUTS.take(tables);
      Model model = tables.model();
      long t0 = CLOCK_SKIN.start();

      try {
         int palette = BonePaletteTexture.uploadRows(packed, count);
         int previousProgram = SkinnedFeedback.useProgram(program);
         rootPose.get(MAT4);
         GL20.glUniformMatrix4fv(uRootPose, false, MAT4);
         rootNormal.get(MAT3);
         GL20.glUniformMatrix3fv(uRootNormal, false, MAT3);
         GL20.glUniform4f(uVertexColor, red, green, blue, alpha);
         GL20.glUniform2i(uLightUV, packedLight & 65535, packedLight >> 16 & 65535);
         GL20.glUniform2i(uOverlayUV, packedOverlay & 65535, packedOverlay >> 16 & 65535);
         GL20.glUniform3i(uEntityInfo, SkinnedFeedback.Iris.entity(), SkinnedFeedback.Iris.blockEntity(), SkinnedFeedback.Iris.item());
         GL20.glUniform1i(uProfileRow, profileRow);
         int previousUnit = GlStateManager._getActiveTexture();
         GlStateManager._activeTexture(33987);
         GlStateManager._bindTexture(palette);
         GlStateManager._activeTexture(previousUnit);
         tables.bind();
         if (vao == 0) {
            vao = GL30.glGenVertexArrays();
         }

         GL30.glBindVertexArray(vao);
         GL11.glEnable(35977);
         GL30.glBindBufferBase(35982, 0, out.vbo);
         GL30.glBeginTransformFeedback(0);

         for (int r = 0; r < 4; r++) {
            int cubes = model.rangeCount(r);
            if (cubes != 0) {
               GL20.glUniform1i(uRange, r);
               GL20.glUniform1i(uCubeBase, model.rangeStart(r));
               GL11.glDrawArrays(0, 0, cubes * ModelTables.quadVertices(r));
            }
         }

         GL30.glEndTransformFeedback();
         FaunaShaders.feedbackBarrier();
         GL30.glBindBufferBase(35982, 0, 0);
         GL11.glDisable(35977);
         VertexBuffer.unbind();
         ModelTables.release();
         SkinnedFeedback.releaseProgram(previousProgram);
      } finally {
         CLOCK_SKIN.end(t0);
      }

      return out;
   }

   private record Deferred(
      ModelTables tables,
      RenderType type,
      Matrix4fc rootPose,
      Matrix3fc rootNormal,
      Matrix4fc modelView,
      float[] rows,
      int count,
      int profileRow,
      int light,
      int overlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
   }
}

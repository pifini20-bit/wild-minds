package com.wildminds.liveengine.render.gpu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import com.wildminds.liveengine.compat.client.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.BonePalettes;
import com.wildminds.liveengine.render.membrane.MembraneProfiles;

public final class ModelSkin {
   private static final Logger LOGGER = Logs.get();
   private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

   private ModelSkin() {
   }

   public static boolean draw(
      FaunaBase body,
      float partialTick,
      Model model,
      List<Model> worn,
      Rig rig,
      RenderType type,
      PoseStack root,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha,
      int layer
   ) {
      return draw(body, partialTick, model, worn, rig, type, root, packedLight, packedOverlay, red, green, blue, alpha, layer, true);
   }

   private static boolean draw(
      FaunaBase body,
      float partialTick,
      Model model,
      List<Model> worn,
      Rig rig,
      RenderType type,
      PoseStack root,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha,
      int layer,
      boolean mayDefer
   ) {
      if (type == null) {
         return true;
      } else {
         BonePalettes.Frame frame = BonePalettes.frame(body.getId());
         if (frame == null) {
            return refuse(body, "no pose this frame");
         } else if (frame.pose().length != model.bones()) {
            return refuse(body, "the pose is not the model's rig");
         } else {
            boolean[] draw = GpuSkin.drawMask(frame.layout());
            boolean[] helperDraw = helperMask(rig, draw);
            Matrix4f rootPose = new Matrix4f(root.last().pose());
            Matrix3f rootNormal = new Matrix3f(root.last().normal());
            boolean direct = layer >= 0
               && !FaunaShaders.packActive()
               && GpuSkin.shaderFor(type) != null
               && FaunaShaders.cubes() != null
               && FaunaShaders.cubesCutout() != null;
            if (direct) {
               Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(rootPose);
               boolean batch = SpeciesBatches.deferring();
               drawDirect(
                  body,
                  partialTick,
                  model,
                  rig,
                  frame,
                  draw,
                  helperDraw,
                  type,
                  modelView,
                  rootNormal,
                  batch,
                  packedLight,
                  packedOverlay,
                  red,
                  green,
                  blue,
                  alpha,
                  layer
               );

               for (Model piece : worn) {
                  drawDirect(
                     body,
                     partialTick,
                     piece,
                     rig,
                     frame,
                     draw,
                     helperDraw,
                     type,
                     modelView,
                     rootNormal,
                     batch,
                     packedLight,
                     packedOverlay,
                     red,
                     green,
                     blue,
                     alpha,
                     layer
                  );
               }

               ModelCheck.run(body, model, rig, frame, draw, helperDraw, partialTick);
               return true;
            } else if (!ModelFeedback.available()) {
               return refuse(body, ModelFeedback.unavailableBecause());
            } else {
               ModelFeedback.draw(
                  ModelTables.of(model),
                  type,
                  rootPose,
                  rootNormal,
                  frame,
                  draw,
                  helperDraw,
                  MembraneProfiles.heights(body, partialTick, model, rig, frame),
                  packedLight,
                  packedOverlay,
                  red,
                  green,
                  blue,
                  alpha,
                  mayDefer
               );

               for (Model piece : worn) {
                  ModelFeedback.draw(
                     ModelTables.of(piece),
                     type,
                     rootPose,
                     rootNormal,
                     frame,
                     draw,
                     helperDraw,
                     MembraneProfiles.heights(body, partialTick, piece, rig, frame),
                     packedLight,
                     packedOverlay,
                     red,
                     green,
                     blue,
                     alpha,
                     mayDefer
                  );
               }

               ModelCheck.run(body, model, rig, frame, draw, helperDraw, partialTick);
               return true;
            }
         }
      }
   }

   private static void drawDirect(
      FaunaBase body,
      float partialTick,
      Model model,
      Rig rig,
      BonePalettes.Frame frame,
      boolean[] draw,
      boolean[] helperDraw,
      RenderType type,
      Matrix4f modelView,
      Matrix3f rootNormal,
      boolean batch,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha,
      int layer
   ) {
      ModelTables tables = ModelTables.of(model);
      float[] heights = MembraneProfiles.heights(body, partialTick, model, rig, frame);
      if (batch) {
         ModelBatches.enqueue(type, tables, frame, draw, helperDraw, heights, modelView, rootNormal, packedLight, packedOverlay, red, green, blue, alpha, layer);
      } else {
         ModelBatches.drawNow(type, tables, frame, draw, helperDraw, heights, modelView, rootNormal, packedLight, packedOverlay, red, green, blue, alpha, layer);
      }
   }

   public static boolean outline(
      FaunaBase body,
      float partialTick,
      Model model,
      List<Model> worn,
      Rig rig,
      RenderType outline,
      PoseStack root,
      int packedLight,
      int packedOverlay,
      MultiBufferSource buffers
   ) {
      int colour = body.getTeamColor();
      float r = (colour >> 16 & 0xFF) / 255.0F;
      float g = (colour >> 8 & 0xFF) / 255.0F;
      float b = (colour & 0xFF) / 255.0F;
      return FaunaShaders.packActive()
         ? emit(body, partialTick, model, worn, rig, buffers.getBuffer(outline), root, r, g, b)
         : draw(body, partialTick, model, worn, rig, outline, root, packedLight, packedOverlay, r, g, b, 1.0F, -1, false);
   }

   private static boolean emit(
      FaunaBase body, float partialTick, Model model, List<Model> worn, Rig rig, VertexConsumer consumer, PoseStack root, float r, float g, float b
   ) {
      BonePalettes.Frame frame = BonePalettes.frame(body.getId());
      if (frame == null) {
         return refuse(body, "no pose this frame");
      } else if (frame.pose().length != model.bones()) {
         return refuse(body, "the pose is not the model's rig");
      } else if (!ModelFeedback.available()) {
         return refuse(body, ModelFeedback.unavailableBecause());
      } else {
         boolean[] draw = GpuSkin.drawMask(frame.layout());
         boolean[] helperDraw = helperMask(rig, draw);
         Matrix4f rootPose = new Matrix4f(root.last().pose());
         Matrix3f rootNormal = new Matrix3f(root.last().normal());
         ModelFeedback.emit(
            ModelTables.of(model),
            rootPose,
            rootNormal,
            frame,
            draw,
            helperDraw,
            MembraneProfiles.heights(body, partialTick, model, rig, frame),
            consumer,
            r,
            g,
            b,
            1.0F
         );

         for (Model piece : worn) {
            ModelFeedback.emit(
               ModelTables.of(piece),
               rootPose,
               rootNormal,
               frame,
               draw,
               helperDraw,
               MembraneProfiles.heights(body, partialTick, piece, rig, frame),
               consumer,
               r,
               g,
               b,
               1.0F
            );
         }

         return true;
      }
   }

   static void forgetRefusals() {
      REPORTED.clear();
   }

   static boolean[] helperMask(Rig rig, boolean[] draw) {
      boolean[] out = new boolean[rig.helpers().size()];

      for (int h = 0; h < out.length; h++) {
         int bone = rig.helpers().get(h).bone();
         out[h] = bone < draw.length && draw[bone];
      }

      return out;
   }

   private static boolean refuse(FaunaBase body, String why) {
      if (REPORTED.add(body.speciesId() + ":" + why)) {
         LOGGER.error("[Model] {} is not drawn: {}", body.speciesId(), why);
      }

      DrawRefusals.say(body.speciesId(), why);
      GpuSkin.note(GpuSkin.Decline.NO_SHADER);
      return false;
   }
}

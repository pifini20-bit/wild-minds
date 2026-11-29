package com.wildminds.liveengine.attack.client.render.builtin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.wildminds.liveengine.compat.client.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import com.wildminds.liveengine.attack.client.render.AttackRenderTypes;
import com.wildminds.liveengine.attack.data.render.ModelRender;
import com.wildminds.liveengine.attack.entity.AttackProjectileEntity;
import com.wildminds.liveengine.render.SkeletonRenderer;

public final class ModelBodyRenderer extends SkeletonRenderer<AttackProjectileEntity> {
   private static final Map<ModelRender, ModelBodyRenderer> CACHE = new HashMap<>();
   private final ModelRender cfg;

   public static ModelBodyRenderer of(ModelRender cfg, Context context) {
      ModelBodyRenderer cached = CACHE.get(cfg);
      if (cached == null) {
         cached = new ModelBodyRenderer(cfg, context);
         CACHE.put(cfg, cached);
      }

      return cached;
   }

   private ModelBodyRenderer(ModelRender cfg, Context context) {
      super(context, List.of());
      this.cfg = cfg;
      this.shadowRadius = 0.0F;
   }

   protected String modelKey(AttackProjectileEntity entity) {
      return this.cfg.model();
   }

   @NotNull
   public Identifier getTextureLocation(@NotNull AttackProjectileEntity entity) {
      return frameTextureOf(this.cfg, entity);
   }

   protected RenderType baseRenderType(AttackProjectileEntity entity) {
      return renderTypeOf(this.cfg, frameTextureOf(this.cfg, entity));
   }

   protected void applyRotations(AttackProjectileEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
   }

   private static Identifier frameTextureOf(ModelRender cfg, AttackProjectileEntity entity) {
      return cfg.frameTexture(cfg.frameAt(entity.getFlightTime()));
   }

   private static RenderType renderTypeOf(ModelRender cfg, Identifier texture) {
      String var2 = cfg.blend();

      return switch (var2) {
         case "additive" -> AttackRenderTypes.additiveEmissive(texture);
         case "cutout", "glow" -> net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(texture);
         default -> net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentEmissive(texture);
      };
   }

   public void render(
      @NotNull AttackProjectileEntity entity,
      float entityYaw,
      float partialTick,
      @NotNull PoseStack poseStack,
      @NotNull MultiBufferSource bufferSource,
      int packedLight
   ) {
      poseStack.pushPose();
      List<Float> size = this.cfg.size();
      float min = size.size() >= 1 ? size.get(0) : 1.0F;
      float max = size.size() >= 2 ? size.get(1) : min;
      float scale = Mth.lerp(entity.getChargeScale(), min, max);
      poseStack.scale(scale, scale, scale);
      float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
      float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
      Quaternionf orientation = new Quaternionf()
         .rotationY(yaw * (float) (Math.PI / 180.0))
         .rotateX(-pitch * (float) (Math.PI / 180.0))
         .rotateY((float) Math.PI);
      if (this.cfg.rollSpeed() != 0.0F) {
         orientation.rotateZ((entity.tickCount + partialTick) * this.cfg.rollSpeed() * (float) (Math.PI / 180.0));
      }

      poseStack.mulPose(orientation);
      int light = "cutout".equals(this.cfg.blend()) ? packedLight : 15728880;
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, light);
      poseStack.popPose();
   }
}

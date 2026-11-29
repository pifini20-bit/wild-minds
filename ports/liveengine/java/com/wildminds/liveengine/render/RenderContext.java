package com.wildminds.liveengine.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wildminds.liveengine.compat.client.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.Entity;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public class RenderContext<T extends Entity> {
   private final SkeletonRenderer<T> renderer;
   private T animatable;
   private Skeleton skeleton;
   private MultiBufferSource multiBufferSource;
   private int packedLight;
   private int packedOverlay;
   private float partialTick;
   private PoseStack poseStack;
   private float red = 1.0F;
   private float green = 1.0F;
   private float blue = 1.0F;
   private float alpha = 1.0F;
   private RenderType renderType;
   private VertexConsumer vertexConsumer;
   private boolean animateOnReRender;

   public RenderContext(SkeletonRenderer<T> renderer) {
      this.renderer = renderer;
   }

   public void populate(
      T animatable,
      Skeleton skeleton,
      MultiBufferSource buffers,
      int packedLight,
      float partialTick,
      PoseStack poseStack,
      RenderType renderType,
      VertexConsumer consumer
   ) {
      this.animatable = animatable;
      this.skeleton = skeleton;
      this.multiBufferSource = buffers;
      this.packedLight = packedLight;
      this.packedOverlay = this.renderer.overlay(animatable, partialTick);
      this.partialTick = partialTick;
      this.poseStack = poseStack;
      this.red = this.green = this.blue = this.alpha = 1.0F;
      this.renderType = renderType;
      this.vertexConsumer = consumer == null && renderType != null ? buffers.getBuffer(renderType) : consumer;
   }

   public SkeletonRenderer<T> renderer() {
      return this.renderer;
   }

   public T animatable() {
      return this.animatable;
   }

   public Skeleton skeleton() {
      return this.skeleton;
   }

   public MultiBufferSource multiBufferSource() {
      return this.multiBufferSource;
   }

   public int packedLight() {
      return this.packedLight;
   }

   public void setPackedLight(int packedLight) {
      this.packedLight = packedLight;
   }

   public int packedOverlay() {
      return this.packedOverlay;
   }

   public void setPackedOverlay(int packedOverlay) {
      this.packedOverlay = packedOverlay;
   }

   public float partialTick() {
      return this.partialTick;
   }

   public PoseStack poseStack() {
      return this.poseStack;
   }

   public float red() {
      return this.red;
   }

   public float green() {
      return this.green;
   }

   public float blue() {
      return this.blue;
   }

   public float alpha() {
      return this.alpha;
   }

   public void setColor(float red, float green, float blue, float alpha) {
      this.red = red;
      this.green = green;
      this.blue = blue;
      this.alpha = alpha;
   }

   public void setAlpha(float alpha) {
      this.alpha = alpha;
   }

   public RenderType renderType() {
      return this.renderType;
   }

   public void setRenderType(RenderType renderType) {
      this.renderType = renderType;
   }

   public VertexConsumer vertexConsumer() {
      return this.vertexConsumer;
   }

   public void setVertexConsumer(VertexConsumer vertexConsumer) {
      this.vertexConsumer = vertexConsumer;
   }

   public boolean animateOnReRender() {
      return this.animateOnReRender;
   }

   public void setAnimateOnReRender(boolean animate) {
      this.animateOnReRender = animate;
   }
}

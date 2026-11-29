package com.wildminds.liveengine.compat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import com.wildminds.liveengine.platform.Logs;

/**
 * A 1.20.1-style entity renderer on 26.2: it draws from the entity itself into a {@link MultiBufferSource}
 * ({@link #render}); 26.2 extracts a state first and submits from it, so the state carries the entity, the frame's
 * partial tick, its light and yaw, and {@link #submit} draws into recorded buffers that are submitted as custom
 * geometry, then vanilla's name tag and leash.
 */
public abstract class LegacyEntityRenderer<T extends Entity> extends EntityRenderer<T, LegacyEntityRenderer.State> {
   private static final Logger LOGGER = Logs.get();
   private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

   public static class State extends EntityRenderState {
      public Entity entity;
      public float partialTick;
      public int light;
      public float yaw;
   }

   protected LegacyEntityRenderer(EntityRendererProvider.Context context) {
      super(context);
   }

   /** The entity's texture (1.20.1's EntityRenderer had it). */
   public abstract Identifier getTextureLocation(T entity);

   /** Draws the entity, 1.20.1's way. */
   public abstract void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight);

   @Override
   public State createRenderState() {
      return new State();
   }

   @Override
   public void extractRenderState(T entity, State state, float partialTick) {
      super.extractRenderState(entity, state, partialTick);
      state.entity = entity;
      state.partialTick = partialTick;
      state.light = this.getPackedLightCoords(entity, partialTick);
      state.yaw = entity.getYRot(partialTick);
   }

   @Override
   @SuppressWarnings("unchecked")
   public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
      if (state.entity != null) {
         RecordedBuffers buffers = new RecordedBuffers();
         poseStack.pushPose();
         try {
            this.render((T) state.entity, state.yaw, state.partialTick, poseStack, buffers, state.light);
            buffers.submit(collector, camera);
         } catch (Throwable t) {
            if (FAILED.add(state.entity.getType().toString())) {
               LOGGER.error("[Render] {} could not be drawn", state.entity.getType(), t);
            }
         } finally {
            poseStack.popPose();
         }
      }
      super.submit(state, poseStack, collector, camera);
   }
}

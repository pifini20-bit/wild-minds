package com.wildminds.liveengine.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.LightCoordsUtil;
import com.wildminds.liveengine.compat.client.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import com.wildminds.liveengine.anim.clip.ClipAnimator;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigCube;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.compat.Verts;
import com.wildminds.liveengine.mixin.BufferBuilderAccessor;
import com.wildminds.liveengine.mixin.OutlineGeneratorAccessor;
import com.wildminds.liveengine.mixin.VertexPairAccessor;

public abstract class SkeletonRenderer<T extends Entity> extends EntityRenderer<T> {
   protected final List<FaunaLayer<T>> layers;
   protected final RenderContext<T> context;
   protected final Matrix4f entityRenderTranslations = new Matrix4f();
   protected final Matrix4f modelRenderTranslations = new Matrix4f();
   protected final Matrix3f modelRenderNormal = new Matrix3f();
   private ClipAnimator<T> animator;
   private VertexConsumer passBuffer;
   private RenderType passType;
   private Matrix4f[] savedPoses = new Matrix4f[0];
   private Matrix3f[] savedNormals = new Matrix3f[0];
   private int boneDepth;
   private final Quaternionf turn = new Quaternionf();
   private final Map<Rig, Skeleton> resting = new IdentityHashMap<>();
   private float[] cubeOut = new float[90];

   protected SkeletonRenderer(Context context, List<? extends FaunaLayer<T>> layers) {
      super(context);
      this.layers = new ArrayList<>(layers);
      this.context = this.createContext();
   }

   protected RenderContext<T> createContext() {
      return new RenderContext<>(this);
   }

   public List<FaunaLayer<T>> layers() {
      return this.layers;
   }

   public Matrix4f entityRenderTranslations() {
      return this.entityRenderTranslations;
   }

   public Matrix4f modelRenderTranslations() {
      return this.modelRenderTranslations;
   }

   public Matrix3f modelRenderNormal() {
      return this.modelRenderNormal;
   }

   protected abstract String modelKey(T var1);

   protected Rig rigFor(T entity) {
      CompiledBodies.Body body = CompiledBodies.of(this.modelKey(entity));
      return body == null ? null : body.drawn();
   }

   protected ClipAnimator<T> animatorFor(T entity) {
      return null;
   }

   protected RenderType baseRenderType(T entity) {
      return net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(this.getTextureLocation(entity));
   }

   public void render(
      @NotNull T entity, float entityYaw, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight
   ) {
      ClipAnimator<T> animator = this.animatorFor(entity);
      Rig rig = this.rigFor(entity);
      Skeleton skeleton;
      if (animator != null) {
         animator.useRig(rig);
         skeleton = animator.skeleton();
      } else {
         skeleton = rig == null ? null : this.resting.computeIfAbsent(rig, Skeleton::new);
      }

      this.animator = animator;
      this.draw(entity, skeleton, partialTick, poseStack, bufferSource, packedLight);
   }

   protected ClipAnimator<T> animator() {
      return this.animator;
   }

   private void draw(T entity, Skeleton skeleton, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      RenderType type = this.renderType(entity, this.getTextureLocation(entity), bufferSource, partialTick, this.baseRenderType(entity), 1.0F);
      this.context.populate(entity, skeleton, bufferSource, packedLight, partialTick, poseStack, type, null);
      poseStack.pushPose();
      this.preRender(this.context, false);

      for (FaunaLayer<T> layer : this.layers) {
         layer.preRender(this.context);
      }

      this.renderModel(this.context, false);
      this.applyLayers(this.context);
      this.postRender(this.context, false);
      poseStack.popPose();
      this.renderFinal(this.context);
   }

   protected void applyLayers(RenderContext<T> context) {
      for (FaunaLayer<T> layer : this.layers) {
         layer.render(context);
      }
   }

   public void reRender(RenderContext<T> context) {
      PoseStack poseStack = context.poseStack();
      poseStack.pushPose();
      this.preRender(context, true);
      this.renderModel(context, true);
      this.postRender(context, true);
      poseStack.popPose();
   }

   protected RenderType renderType(T entity, Identifier texture, MultiBufferSource buffers, float partialTick, RenderType base, float alpha) {
      boolean translucent = entity.isInvisible() && !entity.isInvisibleTo(Minecraft.getInstance().player);
      boolean visible = !entity.isInvisible();
      boolean glowing = Minecraft.getInstance().shouldEntityAppearGlowing(entity);
      boolean hurt = entity instanceof LivingEntity living && (living.hurtTime > 1 || living.isDeadOrDying());
      if (visible && !glowing && hurt) {
         return base != net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture) && base != net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture) ? base : net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(texture);
      } else if (visible && alpha < 1.0F) {
         return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
      } else if (translucent) {
         return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
      } else if (visible) {
         return base;
      } else {
         return glowing ? net.minecraft.client.renderer.rendertype.RenderTypes.outline(texture) : null;
      }
   }

   int overlay(T entity, float partialTick) {
      return !(entity instanceof LivingEntity living)
         ? OverlayTexture.NO_OVERLAY
         : OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(living.hurtTime > 0 || living.deathTime > 0));
   }

   protected void preRender(RenderContext<T> context, boolean isReRender) {
      this.entityRenderTranslations.set(context.poseStack().last().pose());
      T entity = context.animatable();
      if (entity.isInvisible()) {
         context.setAlpha(entity.isInvisibleTo(Minecraft.getInstance().player) ? 0.0F : 0.38F);
      }

      this.preRenderEntry(context);
   }

   protected void preRenderEntry(RenderContext<T> context) {
   }

   protected void postRender(RenderContext<T> context, boolean isReRender) {
      this.postRenderEntry(context);
   }

   protected void postRenderEntry(RenderContext<T> context) {
   }

   protected void renderFinal(RenderContext<T> context) {
      T entity = context.animatable();
      super.render(entity, 0.0F, context.partialTick(), context.poseStack(), context.multiBufferSource(), context.packedLight());
      if (entity instanceof Mob mob && mob.getLeashHolder() != null) {
         this.leash(mob, context.partialTick(), context.poseStack(), context.multiBufferSource(), mob.getLeashHolder());
      }
   }

   protected void renderModel(RenderContext<T> context, boolean isReRender) {
      T entity = context.animatable();
      PoseStack poseStack = context.poseStack();
      poseStack.pushPose();
      this.applyEntityTransforms(entity, poseStack, context.partialTick());
      if ((!isReRender || context.animateOnReRender()) && this.animator != null) {
         this.handleAnimation(this.animator, entity, context.partialTick());
      }

      this.modelRenderTranslations.set(poseStack.last().pose());
      this.modelRenderNormal.set(poseStack.last().normal());
      if (context.vertexConsumer() != null && context.skeleton() != null) {
         VertexConsumer previousBuffer = this.passBuffer;
         RenderType previousType = this.passType;
         this.passBuffer = context.vertexConsumer();
         this.passType = context.renderType();

         try {
            for (Bone bone : context.skeleton().getTopLevelBones()) {
               this.renderRecursively(context, bone, isReRender);
            }
         } finally {
            if (this.passBuffer != null) {
               context.setVertexConsumer(this.passBuffer);
            }

            this.passBuffer = previousBuffer;
            this.passType = previousType;
         }
      }

      poseStack.popPose();
   }

   protected void handleAnimation(ClipAnimator<T> animator, T entity, float partialTick) {
      animator.animate(entity, partialTick);
   }

   private void applyEntityTransforms(T entity, PoseStack poseStack, float partialTick) {
      float bodyYaw = bodyYaw(entity, partialTick);
      if (entity.getPose() == Pose.SLEEPING && entity instanceof LivingEntity living) {
         Direction bed = living.getBedOrientation();
         if (bed != null) {
            float eye = living.getEyeHeight(Pose.STANDING) - 0.1F;
            poseStack.translate(-bed.getStepX() * eye, 0.0F, -bed.getStepZ() * eye);
         }
      }

      float scale = entity instanceof LivingEntity livingx ? livingx.getScale() : 1.0F;
      poseStack.scale(scale, scale, scale);
      this.applyRotations(entity, poseStack, entity.tickCount + partialTick, bodyYaw, partialTick, scale);
   }

   private static float bodyYaw(Entity entity, float partialTick) {
      boolean sits = entity.isPassenger() && entity.getVehicle() != null;
      float body = entity instanceof LivingEntity living ? Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot) : entity.getYRot();
      float head = entity instanceof LivingEntity livingx ? Mth.rotLerp(partialTick, livingx.yHeadRotO, livingx.yHeadRot) : entity.getYHeadRot();
      if (sits && entity.getVehicle() instanceof LivingEntity vehicle) {
         body = Mth.rotLerp(partialTick, vehicle.yBodyRotO, vehicle.yBodyRot);
         float clamped = Mth.clamp(Mth.wrapDegrees(head - body), -85.0F, 85.0F);
         body = head - clamped;
         if (clamped * clamped > 2500.0F) {
            body += clamped * 0.2F;
         }
      }

      return body;
   }

   protected void applyRotations(T entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
      if (entity.isFullyFrozen()) {
         rotationYaw += (float)(Math.cos(entity.tickCount * 3.25) * Math.PI * 0.4);
      }

      if (!entity.hasPose(Pose.SLEEPING)) {
         poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - rotationYaw));
      }

      if (entity instanceof LivingEntity living) {
         float deathMaxRotation = 90.0F;
         if (living.deathTime > 0) {
            float death = (living.deathTime + partialTick - 1.0F) / 20.0F * 1.6F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(Math.min(Mth.sqrt(death), 1.0F) * deathMaxRotation));
         } else if (living.isAutoSpinAttack()) {
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F - living.getXRot()));
            poseStack.mulPose(Axis.YP.rotationDegrees((living.tickCount + partialTick) * -75.0F));
         } else if (entity.hasPose(Pose.SLEEPING)) {
            Direction bed = living.getBedOrientation();
            poseStack.mulPose(Axis.YP.rotationDegrees(bed != null ? bedAngle(bed) : rotationYaw));
            poseStack.mulPose(Axis.ZP.rotationDegrees(deathMaxRotation));
            poseStack.mulPose(Axis.YP.rotationDegrees(270.0F));
         } else if (LivingEntityRenderer.isEntityUpsideDown(living)) {
            poseStack.translate(0.0F, (entity.getBbHeight() + 0.1F) / nativeScale, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
         }
      }
   }

   private static float bedAngle(Direction direction) {
      return switch (direction) {
         case SOUTH -> 90.0F;
         case NORTH -> 270.0F;
         case EAST -> 180.0F;
         default -> 0.0F;
      };
   }

   protected void renderRecursively(RenderContext<T> context, Bone bone, boolean isReRender) {
      if (bone.isHidden()) {
         if (!bone.isHidingChildren()) {
            this.renderChildBones(context, bone, isReRender);
         }
      } else if (bone.getScaleX() != 0.0F || bone.getScaleY() != 0.0F || bone.getScaleZ() != 0.0F) {
         PoseStack poseStack = context.poseStack();
         int slot = this.saveBonePose(poseStack);

         try {
            poseStack.translate(-bone.getPosX() / 16.0F, bone.getPosY() / 16.0F, bone.getPosZ() / 16.0F);
            poseStack.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
            if (bone.getRotZ() != 0.0F) {
               poseStack.mulPose(this.turn.rotationXYZ(0.0F, 0.0F, bone.getRotZ()));
            }

            if (bone.getRotY() != 0.0F) {
               poseStack.mulPose(this.turn.rotationXYZ(0.0F, bone.getRotY(), 0.0F));
            }

            if (bone.getRotX() != 0.0F) {
               poseStack.mulPose(this.turn.rotationXYZ(bone.getRotX(), 0.0F, 0.0F));
            }

            poseStack.scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
            poseStack.translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
            context.setVertexConsumer(this.refreshedBuffer(context));

            for (RigCube cube : bone.getCubes()) {
               this.renderCube(context, cube);
            }

            if (!isReRender) {
               this.applyLayersForBone(context, bone);
            }

            this.renderChildBones(context, bone, isReRender);
         } finally {
            this.restoreBonePose(poseStack, slot);
         }
      }
   }

   protected void renderChildBones(RenderContext<T> context, Bone bone, boolean isReRender) {
      if (!bone.isHidingChildren()) {
         List<Bone> children = bone.getChildBones();
         int i = 0;

         for (int n = children.size(); i < n; i++) {
            this.renderRecursively(context, children.get(i), isReRender);
         }
      }
   }

   protected void applyLayersForBone(RenderContext<T> context, Bone bone) {
      int i = 0;

      for (int n = this.layers.size(); i < n; i++) {
         this.layers.get(i).renderForBone(context, bone);
      }
   }

   private VertexConsumer refreshedBuffer(RenderContext<T> context) {
      VertexConsumer buffer = this.passBuffer != null ? this.passBuffer : context.vertexConsumer();
      RenderType type = this.passType != null ? this.passType : context.renderType();
      if (buffer != null && type != null) {
         VertexConsumer refreshed = this.refresh(buffer, context.multiBufferSource(), type);
         if (refreshed != buffer && this.passBuffer != null) {
            this.passBuffer = refreshed;
         }

         return refreshed;
      } else {
         return buffer;
      }
   }

   protected VertexConsumer refresh(VertexConsumer buffer, MultiBufferSource source, RenderType type) {
      return closed(buffer) ? source.getBuffer(type) : buffer;
   }

   protected static boolean closed(VertexConsumer buffer) {
      if (buffer instanceof BufferBuilder builder) {
         return !building(builder);
      } else if (buffer instanceof OutlineGeneratorAccessor outline) {
         return closed(outline.liberanimalium$delegate());
      } else {
         return !(buffer instanceof VertexPairAccessor pair) ? false : closed(pair.liberanimalium$first()) || closed(pair.liberanimalium$second());
      }
   }

   protected static boolean building(BufferBuilder builder) {
      return !(builder instanceof BufferBuilderAccessor access && !access.liberanimalium$building());
   }

   protected void renderCube(RenderContext<T> context, RigCube cube) {
      CubeMesh mesh = CubeMesh.of(cube);
      com.mojang.blaze3d.vertex.PoseStack.Pose last = context.poseStack().last();
      int quads = mesh.transform(last.pose(), last.normal(), this.cubeOut);
      VertexConsumer buffer = context.vertexConsumer();
      float red = context.red();
      float green = context.green();
      float blue = context.blue();
      float alpha = context.alpha();
      int overlay = context.packedOverlay();
      int light = context.packedLight();
      float[] uv = mesh.uv();
      float[] out = this.cubeOut;
      int q = 0;

      for (int o = 0; q < quads; o += 15) {
         float nx = out[o];
         float ny = out[o + 1];
         float nz = out[o + 2];

         for (int i = 0; i < 4; i++) {
            int p = o + 3 + i * 3;
            int t = (q * 4 + i) * 2;
            Verts.entity(buffer, out[p], out[p + 1], out[p + 2], red, green, blue, alpha, uv[t], uv[t + 1], overlay, light, nx, ny, nz);
         }

         q++;
      }
   }

   private int saveBonePose(PoseStack poseStack) {
      int slot = this.boneDepth++;
      if (slot >= this.savedPoses.length) {
         int size = Math.max(16, this.savedPoses.length * 2);
         Matrix4f[] poses = Arrays.copyOf(this.savedPoses, size);
         Matrix3f[] normals = Arrays.copyOf(this.savedNormals, size);

         for (int i = this.savedPoses.length; i < size; i++) {
            poses[i] = new Matrix4f();
            normals[i] = new Matrix3f();
         }

         this.savedPoses = poses;
         this.savedNormals = normals;
      }

      com.mojang.blaze3d.vertex.PoseStack.Pose last = poseStack.last();
      this.savedPoses[slot].set(last.pose());
      this.savedNormals[slot].set(last.normal());
      return slot;
   }

   private void restoreBonePose(PoseStack poseStack, int slot) {
      com.mojang.blaze3d.vertex.PoseStack.Pose last = poseStack.last();
      last.pose().set(this.savedPoses[slot]);
      last.normal().set(this.savedNormals[slot]);
      this.boneDepth = slot;
   }

   public boolean shouldShowName(@NotNull T entity) {
      double range = entity.isDiscrete() ? 32.0 : 64.0;
      if (!(entity instanceof LivingEntity)) {
         return false;
      } else if (this.entityRenderDispatcher.distanceToSqr(entity) >= range * range) {
         return false;
      } else if (!(entity instanceof Mob) || entity.shouldShowName() || entity.hasCustomName() && entity == this.entityRenderDispatcher.crosshairPickEntity) {
         Minecraft minecraft = Minecraft.getInstance();
         LocalPlayer player = Objects.requireNonNull(minecraft.player);
         boolean visible = !entity.isInvisibleTo(player);
         Team team = entity.getTeam();
         if (team == null) {
            return Minecraft.renderNames() && entity != minecraft.getCameraEntity() && visible && !entity.isVehicle();
         } else {
            Team playerTeam = player.getTeam();

            return switch (team.getNameTagVisibility()) {
               case ALWAYS -> visible;
               case NEVER -> false;
               case HIDE_FOR_OTHER_TEAMS -> playerTeam == null ? visible : team.isAlliedTo(playerTeam) && (team.canSeeFriendlyInvisibles() || visible);
               case HIDE_FOR_OWN_TEAM -> playerTeam == null ? visible : !team.isAlliedTo(playerTeam) && visible;
               default -> throw new IncompatibleClassChangeError();
            };
         }
      } else {
         return false;
      }
   }

   private <E extends Entity> void leash(Mob mob, float partialTick, PoseStack poseStack, MultiBufferSource buffers, E holder) {
      poseStack.pushPose();
      Vec3 hold = holder.getRopeHoldPosition(partialTick);
      double turn = Mth.lerp(partialTick, mob.yBodyRotO, mob.yBodyRot) * (float) (Math.PI / 180.0) + (Math.PI / 2);
      Vec3 offset = mob.getLeashOffset(partialTick);
      double dx = Math.cos(turn) * offset.z + Math.sin(turn) * offset.x;
      double dz = Math.sin(turn) * offset.z - Math.cos(turn) * offset.x;
      double x = Mth.lerp(partialTick, mob.xo, mob.getX()) + dx;
      double y = Mth.lerp(partialTick, mob.yo, mob.getY()) + offset.y;
      double z = Mth.lerp(partialTick, mob.zo, mob.getZ()) + dz;
      poseStack.translate(dx, offset.y, dz);
      float fx = (float)(hold.x - x);
      float fy = (float)(hold.y - y);
      float fz = (float)(hold.z - z);
      VertexConsumer consumer = buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.leash());
      Matrix4f matrix = poseStack.last().pose();
      float scale = Mth.invSqrt(fx * fx + fz * fz) * 0.025F / 2.0F;
      float sz = fz * scale;
      float sx = fx * scale;
      BlockPos from = BlockPos.containing(mob.getEyePosition(partialTick));
      BlockPos to = BlockPos.containing(holder.getEyePosition(partialTick));
      int blockFrom = this.getBlockLightLevel(mob, from);
      int blockTo = holder.isOnFire() ? 15 : holder.level().getBrightness(LightLayer.BLOCK, to);
      int skyFrom = mob.level().getBrightness(LightLayer.SKY, from);
      int skyTo = mob.level().getBrightness(LightLayer.SKY, to);

      for (int i = 0; i <= 24; i++) {
         leashPair(consumer, matrix, fx, fy, fz, blockFrom, blockTo, skyFrom, skyTo, 0.025F, 0.025F, sz, sx, i, false);
      }

      for (int i = 24; i >= 0; i--) {
         leashPair(consumer, matrix, fx, fy, fz, blockFrom, blockTo, skyFrom, skyTo, 0.025F, 0.0F, sz, sx, i, true);
      }

      poseStack.popPose();
   }

   private static void leashPair(
      VertexConsumer consumer,
      Matrix4f matrix,
      float x,
      float y,
      float z,
      int blockFrom,
      int blockTo,
      int skyFrom,
      int skyTo,
      float width,
      float lift,
      float sz,
      float sx,
      int index,
      boolean reverse
   ) {
      float along = index / 24.0F;
      int block = (int)Mth.lerp(along, blockFrom, blockTo);
      int sky = (int)Mth.lerp(along, skyFrom, skyTo);
      int light = LightCoordsUtil.pack(block, sky);
      float shade = index % 2 == (reverse ? 1 : 0) ? 0.7F : 1.0F;
      float r = 0.5F * shade;
      float g = 0.4F * shade;
      float b = 0.3F * shade;
      float px = x * along;
      float py = y > 0.0F ? y * along * along : y - y * (1.0F - along) * (1.0F - along);
      float pz = z * along;
      consumer.vertex(matrix, px - sz, py + lift, pz + sx).color(r, g, b, 1.0F).uv2(light).endVertex();
      consumer.vertex(matrix, px + sz, py + width - lift, pz - sx).color(r, g, b, 1.0F).uv2(light).endVertex();
   }
}

package com.wildminds.liveengine.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import com.wildminds.liveengine.anim.ExpressionEventClient;
import com.wildminds.liveengine.anim.clip.ClipAnimator;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.BoneMatrices;
import com.wildminds.liveengine.attack.data.AttackDefinition;
import com.wildminds.liveengine.attack.data.MuzzleConfig;
import com.wildminds.liveengine.attack.runtime.MuzzleAnchor;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.body.anim.data.PerEntityHeadMatrixExtractor;
import com.wildminds.liveengine.body.anim.extraction.CameraBoneExtractor;
import com.wildminds.liveengine.body.locomotion.ClimbEngine;
import com.wildminds.liveengine.chassis.FaunaAnimator;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.FlightWatch;
import com.wildminds.liveengine.chassis.ShoulderFooting;
import com.wildminds.liveengine.chassis.component.FaunaFlightRotationComponent;
import com.wildminds.liveengine.chassis.component.ranged.OmniAttackHandler;
import com.wildminds.liveengine.genetics.GeneticsSpawner;
import com.wildminds.liveengine.genetics.client.GeneticsTextureCache;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.gpu.BonePaletteTexture;
import com.wildminds.liveengine.render.gpu.FaunaShaders;
import com.wildminds.liveengine.render.gpu.GpuSkin;
import com.wildminds.liveengine.render.gpu.LayeredConsumer;
import com.wildminds.liveengine.render.gpu.ModelBatches;
import com.wildminds.liveengine.render.gpu.ModelFeedback;
import com.wildminds.liveengine.render.gpu.ModelSkin;
import com.wildminds.liveengine.render.gpu.ModelTables;
import com.wildminds.liveengine.render.gpu.SkinnedFeedback;
import com.wildminds.liveengine.render.gpu.SkinnedMesh;
import com.wildminds.liveengine.render.gpu.SpeciesBatches;
import com.wildminds.liveengine.render.gpu.SpeciesTextureArrays;
import com.wildminds.liveengine.render.layer.BoneAudience;
import com.wildminds.liveengine.render.layer.BoneNames;
import com.wildminds.liveengine.render.layer.CarriedItemLayer;
import com.wildminds.liveengine.render.layer.LayerAudience;
import com.wildminds.liveengine.render.layer.MuzzleGlowLayer;
import com.wildminds.liveengine.render.layer.StuckArrowLayer;
import com.wildminds.liveengine.render.layer.WingMembraneLayer;
import com.wildminds.liveengine.render.membrane.MembraneFlex;
import com.wildminds.liveengine.render.nametag.NametagLooks;
import com.wildminds.liveengine.render.nametag.NametagSkinConfig;
import com.wildminds.liveengine.render.nametag.NametagSkinManager;
import com.wildminds.liveengine.render.vfx.FaunaWingTrail;
import com.wildminds.liveengine.render.vfx.FaunaWingTrailManager;
import com.wildminds.liveengine.render.vfx.FaunaWingTrailRenderer;
import com.wildminds.liveengine.render.vfx.LightningBoltRenderer;
import com.wildminds.liveengine.render.vfx.NoseRule;
import com.wildminds.liveengine.ride.render.RiderAnimator;
import com.wildminds.liveengine.util.PerfClock;

public class FaunaRenderer<T extends FaunaBase> extends SkeletonRenderer<T> {
   private static final Map<Integer, ResourceLocation> textureCache = new ConcurrentHashMap<>();
   private static final Map<Integer, String> cacheKeyMap = new ConcurrentHashMap<>();
   private static final Map<Integer, Boolean> saddleStateCache = new ConcurrentHashMap<>();
   private static final Map<Integer, String> customNameCache = new ConcurrentHashMap<>();
   private static final ThreadLocal<String> NEXT_BINDING = new ThreadLocal<>();
   private static final ThreadLocal<Float> savedPitch = ThreadLocal.withInitial(() -> 0.0F);
   private static final ThreadLocal<Float> savedPitchO = ThreadLocal.withInitial(() -> 0.0F);
   private static final ThreadLocal<Boolean> wasRolling = ThreadLocal.withInitial(() -> false);
   private static final ThreadLocal<Integer> renderDepth = ThreadLocal.withInitial(() -> 0);
   public static final float SHADOW_PER_WIDTH = 0.75F;
   private final float shadowPerWidth;
   private final String species;
   private static volatile int generation;
   private static final PerfClock.Section MODEL = PerfClock.client("model.render");
   private static final PerfClock.Section BONES = PerfClock.client("model.bones");
   private static final PerfClock.Section LAYERS_FLAT = PerfClock.client("gpu.layers");
   private static final PerfClock.Section LAYERS = PerfClock.client("model.layers");
   private static final PerfClock.Section PRE = PerfClock.client("model.pre");
   private static final PerfClock.Section POST = PerfClock.client("model.post");
   private static final PerfClock.Section FINAL = PerfClock.client("model.final");
   private static final PerfClock.Section LAYERS_RENDER = PerfClock.client("model.layers.render");
   private static final PerfClock.Section FLUSH = PerfClock.client("model.flush");
   private final LayerAudience audience = new LayerAudience();
   private boolean gpuActive;
   private boolean gpuDone;
   private boolean gpuAsked;
   private boolean compiledActive;
   private int depth;
   private static FaunaBase memoEntity;
   private static int memoFrame = Integer.MIN_VALUE;
   private static ResourceLocation memoLocation;
   private static final Map<Integer, int[]> OFFSCREEN_TICK = new ConcurrentHashMap<>();
   private static final Map<Integer, int[]> RENDER_FRAME = new ConcurrentHashMap<>();
   private static final PerfClock.Section CLOCK_FIRST = PerfClock.client("render.first");
   private static final PerfClock.Section CLOCK_REPEAT = PerfClock.client("render.repeat");
   private static boolean repeatLogged;
   private static final PerfClock.Section CLOCK_RENDER = PerfClock.client("render");
   private static final PerfClock.Section CLOCK_PROLOGUE = PerfClock.client("render.prologue");
   private static final PerfClock.Section CLOCK_EPILOGUE = PerfClock.client("render.epilogue");

   private static String bindingFor(String species) {
      String key = NEXT_BINDING.get();
      return key != null ? key : species;
   }

   public FaunaRenderer(Context context, String species) {
      this(context, species, List.of());
   }

   public FaunaRenderer(Context context, String species, List<? extends FaunaLayer<T>> speciesLayers) {
      this(context, species, speciesLayers, 0.75F);
   }

   public FaunaRenderer(Context context, String species, List<? extends FaunaLayer<T>> speciesLayers, float shadowPerWidth) {
      super(context, layersFor(speciesLayers));
      this.species = species;
      this.shadowPerWidth = shadowPerWidth;
      this.shadowRadius = shadowPerWidth;
   }

   private static <T extends FaunaBase> List<FaunaLayer<T>> layersFor(List<? extends FaunaLayer<T>> speciesLayers) {
      List<FaunaLayer<T>> layers = new ArrayList<>();
      layers.add(new FaunaRenderer.HeadExtractionLayer<>());
      layers.add(new WingMembraneLayer<>());
      layers.add(new CarriedItemLayer<>());
      layers.add(new MuzzleGlowLayer<>());
      layers.add(new StuckArrowLayer<>());
      layers.addAll(speciesLayers);
      return layers;
   }

   protected String modelKey(T body) {
      return body.speciesId();
   }

   @NotNull
   public ResourceLocation getTextureLocation(@NotNull T body) {
      return getTextureLocationCached(body);
   }

   protected RenderType baseRenderType(T body) {
      return RenderType.entityTranslucent(getTextureLocationCached(body));
   }

   protected Rig rigFor(T body) {
      CompiledBodies.Body compiled = CompiledBodies.of(body.getId(), body.speciesId());
      return compiled == null ? null : compiledRig(body, compiled);
   }

   private static Rig compiledRig(FaunaBase body, CompiledBodies.Body compiled) {
      return compiled.drawn();
   }

   private static List<Model> wornModels(FaunaBase body) {
      if (!body.isSaddled()) {
         return List.of();
      } else {
         CompiledBodies.Body compiled = CompiledBodies.of(body.getId(), body.speciesId());
         if (compiled == null) {
            return List.of();
         } else {
            Model saddle = CompiledBodies.worn(compiled, saddleKey(compiled.modelKey()));
            return saddle == null ? List.of() : List.of(saddle);
         }
      }
   }

   public static String saddleKey(String species) {
      return species + "_lvl1saddle";
   }

   protected ClipAnimator<T> animatorFor(T body) {
      FaunaAnimator<?> animator = body.getAnimatorOrNull();
      if (animator != null && animator.generation() == generation) {
         return (ClipAnimator<T>)animator;
      } else {
         FaunaAnimator<T> made = new FaunaAnimator<>(this.species, bindingFor(this.species), generation);
         made.registerLayers();
         body.setAnimator(made);
         return made;
      }
   }

   @Override
   protected void preRenderEntry(RenderContext<T> context) {
      preRender(context);
   }

   @Override
   protected void postRenderEntry(RenderContext<T> context) {
      postRender(context);
   }

   @Override
   protected RenderContext<T> createContext() {
      return new FaunaRenderer.LayeredContext<>(this);
   }

   protected RenderType renderType(
      T animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick, RenderType defaultRenderType, float alpha
   ) {
      FaunaRenderer.LayeredContext<T> layered = (FaunaRenderer.LayeredContext<T>)this.context;
      layered.layer = -1;
      layered.vanillaChoice = null;
      RenderType chosen = super.renderType(animatable, texture, bufferSource, partialTick, defaultRenderType, alpha);
      boolean plain = chosen == RenderType.entityTranslucent(texture) && alpha >= 1.0F && !animatable.isInvisible();
      boolean hurt = chosen == RenderType.entityCutoutNoCull(texture);
      if ((plain || hurt) && GpuSkin.enabled() && FaunaShaders.available() && !FaunaShaders.packActive() && !(bufferSource instanceof OutlineBufferSource)) {
         String species = animatable.animSpeciesId();
         int found = SpeciesTextureArrays.layerFor(species, texture);
         if (found >= 0) {
            layered.layer = found;
            layered.vanillaChoice = plain ? FaunaRenderTypes.translucent(texture) : chosen;
            return plain ? FaunaRenderTypes.speciesTranslucent(species) : FaunaRenderTypes.speciesCutout(species);
         }
      }

      if (plain) {
         return FaunaRenderTypes.translucent(texture);
      } else {
         FaunaRenderTypes.noteChosen(chosen, hurt ? FaunaRenderTypes.Kind.HURT : FaunaRenderTypes.Kind.OTHER);
         return chosen;
      }
   }

   @Override
   protected void preRender(RenderContext<T> context, boolean isReRender) {
      long start = PRE.start();
      super.preRender(context, isReRender);
      PRE.end(start);
   }

   @Override
   protected void postRender(RenderContext<T> context, boolean isReRender) {
      long start = POST.start();
      super.postRender(context, isReRender);
      POST.end(start);
   }

   @Override
   protected void renderFinal(RenderContext<T> context) {
      long start = FINAL.start();
      super.renderFinal(context);
      FINAL.end(start);
   }

   @Override
   protected void applyLayers(RenderContext<T> context) {
      long start = LAYERS_RENDER.start();
      super.applyLayers(context);
      LAYERS_RENDER.end(start);
   }

   private Set<String> audienceFor(RenderContext<T> context) {
      return this.audience.build(this.layers.size(), (index, into) -> {
         if (this.layers.get(index) instanceof BoneAudience declaring) {
            declaring.wantedBones(context, into);
            return true;
         } else {
            return false;
         }
      });
   }

   private void dispatchLayers(RenderContext<T> context, Bone bone, boolean everyone) {
      if (!everyone) {
         String name = bone.getName();

         for (int n = 0; n < this.audience.activeCount(); n++) {
            if (this.audience.wants(n, name)) {
               this.layers.get(this.audience.activeLayer(n)).renderForBone(context, bone);
            }
         }
      } else {
         long start = LAYERS.start();
         int i = 0;

         for (int nx = this.layers.size(); i < nx; i++) {
            this.layers.get(i).renderForBone(context, bone);
         }

         LAYERS.end(start);
      }
   }

   @Override
   protected void applyLayersForBone(RenderContext<T> context, Bone bone) {
      this.dispatchLayers(context, bone, true);
   }

   @Override
   protected void renderModel(RenderContext<T> context, boolean isReRender) {
      long start = MODEL.start();
      boolean wasActive = this.gpuActive;
      boolean wasDone = this.gpuDone;
      boolean wasAsked = this.gpuAsked;
      boolean wasCompiled = this.compiledActive;
      this.gpuActive = false;
      this.gpuDone = false;
      this.gpuAsked = false;
      this.compiledActive = false;

      try {
         super.renderModel(context, isReRender);
      } finally {
         this.gpuActive = wasActive;
         this.gpuDone = wasDone;
         this.gpuAsked = wasAsked;
         this.compiledActive = wasCompiled;
         MODEL.end(start);
      }
   }

   private GpuSkin.Decline wantsGpu(RenderContext<T> context, boolean isReRender) {
      if (isReRender) {
         return GpuSkin.Decline.RE_RENDER;
      } else {
         T body = (T)context.animatable();
         if (body == null) {
            return GpuSkin.Decline.NO_MODEL;
         } else {
            return context.multiBufferSource() instanceof OutlineBufferSource
               ? GpuSkin.Decline.OUTLINE
               : GpuSkin.why(body.getId(), context.skeleton(), context.renderType());
         }
      }
   }

   protected void handleAnimation(ClipAnimator<T> animator, T animatable, float partialTick) {
      Skeleton model = animator.skeleton();
      boolean evaluated = PoseInterpolator.evaluate(animatable, model, partialTick);
      if (evaluated) {
         super.handleAnimation(animator, animatable, partialTick);
         PoseInterpolator.captured(animatable, model, partialTick);
      }

      if (PoseInterpolator.path() == PoseInterpolator.Path.TICK && model != null) {
         FaunaProceduralAnimator.applyWorldAnchored(animatable, model, partialTick);
         PoseInterpolator.refreshMarks(animatable.getId(), model);
      }

      if (BodyWatch.watching(animatable.getId())) {
         BodyWatch.sample(animatable, model, partialTick, evaluated);
      }
   }

   @Override
   protected void renderRecursively(RenderContext<T> context, Bone bone, boolean isReRender) {
      if (this.depth == 0 && !this.gpuAsked) {
         Model compiled = ModelAssets.modelOf(context.skeleton().rig());
         if (compiled != null) {
            this.gpuAsked = true;
            this.compiledActive = true;
            long start = BONES.start();

            try {
               this.renderCompiled(context, compiled, isReRender);
            } finally {
               BONES.end(start);
            }

            return;
         }
      }

      if (!this.compiledActive) {
         if (this.depth == 0 && !this.gpuAsked) {
            this.gpuAsked = true;
            GpuSkin.Decline why = this.wantsGpu(context, isReRender);
            GpuSkin.note(why);
            this.gpuActive = why == GpuSkin.Decline.NONE;
         }

         if (this.gpuActive && this.depth == 0) {
            if (this.gpuDone) {
               return;
            }

            this.gpuDone = true;
            long start = BONES.start();

            boolean drew;
            try {
               drew = this.renderOnGpu(context);
            } finally {
               BONES.end(start);
            }

            if (drew) {
               return;
            }

            this.gpuActive = false;
         }

         long start = this.depth++ == 0 ? BONES.start() : 0L;

         try {
            super.renderRecursively(context, bone, isReRender);
         } finally {
            if (--this.depth == 0) {
               BONES.end(start);
            }
         }
      }
   }

   private static boolean outlined(RenderContext<?> context) {
      if (context.multiBufferSource() instanceof OutlineBufferSource) {
         return true;
      } else {
         Minecraft mc = Minecraft.getInstance();
         return !FaunaShaders.shadowPass() && mc.levelRenderer.shouldShowEntityOutlines() && mc.shouldEntityAppearGlowing(context.animatable());
      }
   }

   private void renderCompiled(RenderContext<T> context, Model model, boolean isReRender) {
      T body = (T)context.animatable();
      PoseStack stack = context.poseStack();
      if (BonePalettes.frame(body.getId()) == null) {
         BonePalettes.update(body.getId(), context.skeleton(), FaunaProceduralAnimator.modelToWorld());
      }

      if (!isReRender) {
         this.dispatchFlat(context);
      }

      List<Model> worn = wornModels(body);
      Rig rig = context.skeleton().rig();
      int layer = context instanceof FaunaRenderer.LayeredContext<?> layered ? layered.layer() : -1;
      boolean drew = ModelSkin.draw(
         body,
         context.partialTick(),
         model,
         worn,
         rig,
         context.renderType(),
         stack,
         context.packedLight(),
         context.packedOverlay(),
         context.red(),
         context.green(),
         context.blue(),
         context.alpha(),
         isReRender ? -1 : layer
      );
      if (drew) {
         GpuSkin.note(GpuSkin.Decline.NONE);
      }

      if (!isReRender && outlined(context)) {
         ModelSkin.outline(
            body,
            context.partialTick(),
            model,
            worn,
            rig,
            RenderType.outline(getTextureLocationCached(body)),
            stack,
            context.packedLight(),
            context.packedOverlay(),
            context.multiBufferSource()
         );
      }
   }

   private void dispatchFlat(RenderContext<T> context) {
      T body = (T)context.animatable();
      BonePalettes.Frame frame = BonePalettes.frame(body.getId());
      if (frame != null) {
         PoseStack stack = context.poseStack();
         Matrix4f rootPose = new Matrix4f(stack.last().pose());
         Matrix3f rootNormal = new Matrix3f(stack.last().normal());
         BoneMatrices layout = frame.layout();
         boolean[] reachable = GpuSkin.reachableMask(layout);
         long layers = LAYERS_FLAT.start();

         try {
            Set<String> audience = this.audienceFor(context);

            for (int i = 0; i < layout.size(); i++) {
               if (reachable[i]) {
                  Bone at = layout.bone(i);
                  if (audience == null || audience.contains(at.getName())) {
                     stack.pushPose();
                     stack.last().pose().set(rootPose).mul(frame.pose()[i]);
                     stack.last().normal().set(rootNormal).mul(frame.normals()[i]);
                     this.dispatchLayers(context, at, audience == null);
                     stack.popPose();
                  }
               }
            }
         } finally {
            LAYERS_FLAT.end(layers);
         }
      }
   }

   private boolean renderOnGpu(RenderContext<T> context) {
      T body = (T)context.animatable();
      Skeleton model = context.skeleton();
      BonePalettes.Frame frame = BonePalettes.frame(body.getId());
      if (frame == null) {
         return false;
      } else {
         PoseStack stack = context.poseStack();
         Matrix4f rootPose = new Matrix4f(stack.last().pose());
         Matrix3f rootNormal = new Matrix3f(stack.last().normal());
         BoneMatrices layout = frame.layout();
         boolean[] reachable = GpuSkin.reachableMask(layout);
         long layers = LAYERS_FLAT.start();

         try {
            Set<String> audience = this.audienceFor(context);

            for (int i = 0; i < layout.size(); i++) {
               if (reachable[i]) {
                  Bone at = layout.bone(i);
                  if (audience == null || audience.contains(at.getName())) {
                     stack.pushPose();
                     stack.last().pose().set(rootPose).mul(frame.pose()[i]);
                     stack.last().normal().set(rootNormal).mul(frame.normals()[i]);
                     this.dispatchLayers(context, at, audience == null);
                     stack.popPose();
                  }
               }
            }
         } finally {
            LAYERS_FLAT.end(layers);
         }

         int layer = context instanceof FaunaRenderer.LayeredContext<?> layered ? layered.layer() : -1;
         return GpuSkin.draw(
            body.getId(),
            model,
            context.renderType(),
            stack,
            context.packedLight(),
            context.packedOverlay(),
            context.red(),
            context.green(),
            context.blue(),
            context.alpha(),
            layer
         );
      }
   }

   @Override
   protected VertexConsumer refresh(VertexConsumer buffer, MultiBufferSource source, RenderType type) {
      if (buffer instanceof LayeredConsumer layered) {
         if (building(layered.builder())) {
            return layered;
         } else {
            VertexConsumer fresh = source.getBuffer(type);
            return (VertexConsumer)(fresh instanceof BufferBuilder builder ? new LayeredConsumer(builder, layered.layer()) : fresh);
         }
      } else {
         return super.refresh(buffer, source, type);
      }
   }

   private static <T extends FaunaBase> void preRender(RenderContext<T> context) {
      FaunaProceduralAnimator.setCurrentModel(context.skeleton());
      T body = (T)context.animatable();
      PoseStack poseStack = context.poseStack();
      float partialTick = context.partialTick();
      renderDepth.set(renderDepth.get() + 1);
      if (renderDepth.get() <= 1) {
         FaunaProceduralAnimator.setRenderTransform(poseStack, context.renderer().entityRenderTranslations());
         if (body.getVehicle() instanceof Player owner) {
            wasRolling.set(true);
            savedPitch.set(body.getXRot());
            savedPitchO.set(body.xRotO);
            poseStack.last().pose().mul(ShoulderFooting.modelFrame(body, owner, partialTick, ShoulderFooting.renderYaw(body, partialTick)));
            body.setXRot(0.0F);
            body.xRotO = 0.0F;
         } else {
            ClimbEngine climb = body.isClimbing() ? body.componentRegistry.get(ClimbEngine.class) : null;
            if (climb != null) {
               wasRolling.set(true);
               savedPitch.set(body.getXRot());
               savedPitchO.set(body.xRotO);
               float vanillaYaw = Mth.rotLerp(partialTick, body.yBodyRotO, body.yBodyRot);
               Matrix4f transform = new Matrix4f();
               transform.translate(0.0F, body.getBbHeight() / 2.0F, 0.0F);
               transform.rotate(climb.attitude(partialTick));
               transform.translate(0.0F, (float)(-climb.standOff(partialTick)), 0.0F);
               transform.rotate(Axis.YP.rotationDegrees(vanillaYaw + 180.0F));
               poseStack.last().pose().mul(transform);
               body.setXRot(0.0F);
               body.xRotO = 0.0F;
            } else {
               if (body.supportsThreeDMedium()) {
                  FaunaFlightRotationComponent rotComp = body.componentRegistry.get(FaunaFlightRotationComponent.class);
                  if (rotComp != null && body.inThreeDMedium()) {
                     FlightWatch.renderBranch(body, (body.isAquatic() ? "SWIM" : "FLIGHT") + (rotComp.isRolling() ? "(3D)" : "(2D)"));
                     wasRolling.set(true);
                     savedPitch.set(body.getXRot());
                     savedPitchO.set(body.xRotO);
                     float vanillaYaw = Mth.rotLerp(partialTick, body.yBodyRotO, body.yBodyRot);
                     if (!rotComp.isRolling()) {
                        rotComp.flush2DIntent(
                           vanillaYaw,
                           -Mth.lerp(partialTick, body.xRotO, body.getXRot()) * (float) (Math.PI / 180.0),
                           rotComp.getRoll(partialTick) * (float) (Math.PI / 180.0)
                        );
                     }

                     Quaternionf orientation = rotComp.getRenderOrientation(partialTick);
                     if (rotComp.isRolling()) {
                        orientation.mul(new Quaternionf().rotationZ(rotComp.getStrafeLean(partialTick) * (float) (Math.PI / 180.0)));
                     }

                     float[] wind = rotComp.windLean(partialTick);
                     if (wind[0] != 0.0F || wind[2] != 0.0F) {
                        orientation.mul(new Quaternionf().rotationYXZ(0.0F, wind[0] * (float) (Math.PI / 180.0), wind[2] * (float) (Math.PI / 180.0)));
                     }

                     float sinkLean = rotComp.getSinkLean(partialTick);
                     if (sinkLean > 0.001F) {
                        orientation.mul(new Quaternionf().rotationX(-sinkLean * (float) (Math.PI / 180.0)));
                     }

                     float halfHeight = body.getBbHeight() / 2.0F;
                     Matrix4f transform = new Matrix4f();
                     transform.translate(0.0F, halfHeight, 0.0F);
                     transform.rotate(orientation);
                     transform.translate(0.0F, -halfHeight, 0.0F);
                     transform.rotate(Axis.YP.rotationDegrees(vanillaYaw + 180.0F));
                     poseStack.last().pose().mul(transform);
                     body.setXRot(0.0F);
                     body.xRotO = 0.0F;
                  } else {
                     FlightWatch.renderBranch(body, rotComp == null ? "NO-ROTCOMP" : "NOT-FLYING(client)");
                     wasRolling.set(false);
                  }
               } else {
                  FlightWatch.renderBranch(body, "NO-FLIGHT-SPECIES");
                  wasRolling.set(false);
               }
            }
         }
      }
   }

   private static <T extends FaunaBase> void postRender(RenderContext<T> context) {
      int depth = renderDepth.get();
      if (depth > 0) {
         renderDepth.set(depth - 1);
      }

      if (depth == 1 && wasRolling.get()) {
         T body = (T)context.animatable();
         body.setXRot(savedPitch.get());
         body.xRotO = savedPitchO.get();
         wasRolling.set(false);
      }
   }

   public static <T extends FaunaBase> ResourceLocation getTextureLocationCached(T entity) {
      ResourceLocation swapped = CompiledBodies.texture(entity.getId(), entity.speciesId());
      if (swapped != null) {
         return swapped;
      } else {
         int frame = PerfClock.frameId();
         if (entity == memoEntity && frame == memoFrame) {
            return memoLocation;
         } else {
            ResourceLocation location = getTextureLocationValidated(entity);
            memoEntity = entity;
            memoFrame = frame;
            memoLocation = location;
            return location;
         }
      }
   }

   private static <T extends FaunaBase> ResourceLocation getTextureLocationValidated(T entity) {
      int id = entity.getId();
      ResourceLocation cached = textureCache.get(id);
      if (cached != null) {
         if (!cacheKeyMap.containsKey(id) || GeneticsTextureCache.INSTANCE.isStillValid(cached)) {
            return cached;
         }

         releaseOldRef(id);
         textureCache.remove(id);
      }

      FaunaRenderer.Skin skin = composedTexture(entity);
      textureCache.put(id, skin.location());
      if (skin.key() != null) {
         cacheKeyMap.put(id, skin.key());
         GeneticsTextureCache.INSTANCE.addRef(skin.key());
      }

      return skin.location();
   }

   @Nullable
   private static <T extends FaunaBase> NametagSkinConfig getActiveNametagSkin(T entity) {
      String name = entity.variantSkin();
      if (name.isEmpty()) {
         if (!entity.hasCustomName()) {
            return null;
         }

         name = entity.getCustomName().getString();
      }

      String speciesId = entity.speciesId();
      return NametagSkinManager.getConfig(speciesId, name);
   }

   private static <T extends FaunaBase> FaunaRenderer.Skin composedTexture(T entity) {
      GeneticsTextureCache cache = GeneticsTextureCache.INSTANCE;
      ResourceLocation saddleOverlay = entity.isSaddled() ? getSaddleTextureLocation(entity) : null;
      NametagSkinConfig nametagConfig = getActiveNametagSkin(entity);
      if (nametagConfig != null && nametagConfig.composed()) {
         String name = entity.variantSkin().isEmpty() ? entity.getCustomName().getString() : entity.variantSkin();
         GeneticsSpawner.SpawnResult look = NametagLooks.of(entity.speciesId(), name, nametagConfig.genetics());
         if (look != null) {
            ResourceLocation overlay = nametagConfig.applySaddle() ? saddleOverlay : null;
            return new FaunaRenderer.Skin(
               cache.getOrCompose(look.genotype, entity.speciesId(), overlay, look.paletteDraws),
               cache.buildCacheKey(look.genotype, entity.speciesId(), overlay, look.paletteDraws)
            );
         }
      } else if (nametagConfig != null) {
         ResourceLocation baseTexture = nametagConfig.texture();
         if (entity.isSaddled() && nametagConfig.applySaddle()) {
            return new FaunaRenderer.Skin(cache.getOrComposeNametagSkin(baseTexture, saddleOverlay), cache.buildNametagCacheKey(baseTexture, saddleOverlay));
         }

         return new FaunaRenderer.Skin(baseTexture, null);
      }

      if (entity.hasGenotype()) {
         String speciesId = entity.speciesId();
         return new FaunaRenderer.Skin(
            cache.getOrCompose(entity.getGenotype(), speciesId, saddleOverlay, entity.getPaletteDraws()),
            cache.buildCacheKey(entity.getGenotype(), speciesId, saddleOverlay, entity.getPaletteDraws())
         );
      } else {
         String species = entity.speciesId();
         return new FaunaRenderer.Skin(SpeciesAssets.locate("textures/entity/" + species + "/" + species + "_default.png"), null);
      }
   }

   @Nullable
   public static FaunaRenderer.SeatStandIn seatStandIn(FaunaBase body, String bone) {
      CompiledBodies.Body compiled = CompiledBodies.of(body.getId(), body.speciesId());
      Rig rig = compiled == null ? null : compiled.rig();
      RigBone seat = rig == null ? null : rig.bone(bone);
      return seat != null && seat.parent() >= 0
         ? new FaunaRenderer.SeatStandIn(rig.bone(seat.parent()).name(), new Vector3f(seat.pivotX(), seat.pivotY(), seat.pivotZ()))
         : null;
   }

   private static <T extends FaunaBase> ResourceLocation getSaddleTextureLocation(T entity) {
      String species = entity.speciesId();
      return SpeciesAssets.locate("textures/entity/genetics/" + species + "/saddle_iron.png");
   }

   public static void clearTextureCache(int bodyId) {
      releaseOldRef(bodyId);
      textureCache.remove(bodyId);
   }

   public static void clearAllCaches() {
      for (String key : cacheKeyMap.values()) {
         GeneticsTextureCache.INSTANCE.releaseRef(key);
      }

      textureCache.clear();
      cacheKeyMap.clear();
      saddleStateCache.clear();
      customNameCache.clear();
      FaunaRenderer.WingTipPositionCache.cache.clear();
      MembraneFlex.clear();
      CubeMesh.invalidate();
      ModelAssets.clear();
      CompiledBodies.clear();
      generation++;
      BoneMatrices.clear();
      SkinnedMesh.clear();
      BonePaletteTexture.release();
      SpeciesTextureArrays.release();
      SpeciesBatches.release();
      SkinnedFeedback.releaseOutputs();
      ModelFeedback.releaseOutputs();
      ModelBatches.release();
      ModelTables.clear();
      GpuSkin.clear();
      BoneNames.clear();
      BonePalettes.clear();
      ModelMesh.clear();
      PoseInterpolator.clear();
   }

   public static void onBodyRemoved(FaunaBase body) {
      int id = body.getId();
      releaseOldRef(id);
      textureCache.remove(id);
      saddleStateCache.remove(id);
      customNameCache.remove(id);
      FaunaRenderer.WingTipPositionCache.clear(id);
      MembraneFlex.forget(body.getUUID());
      FaunaProceduralAnimator.forget(id);
      RENDER_FRAME.remove(id);
      OFFSCREEN_TICK.remove(id);
      RigLod.forget(id);
      PoseInterpolator.forget(id);
      BonePalettes.forget(id);
      CompiledBodies.forget(id);
      GpuSkin.forget(id);
      if (memoEntity == body) {
         memoEntity = null;
      }

      ExpressionEventClient.forget(id);
      BoneSpots.forget(id);
      RiderMatrixDataflow.remove(id);
      CameraBoneExtractor.remove(id);
      LightningBoltRenderer.forget(body.getUUID());
   }

   private static void releaseOldRef(int entityId) {
      String oldKey = cacheKeyMap.remove(entityId);
      if (oldKey != null) {
         GeneticsTextureCache.INSTANCE.releaseRef(oldKey);
      }
   }

   private void handleVisualStateChanges(T body) {
      int id = body.getId();
      Boolean lastSaddled = saddleStateCache.get(id);
      boolean currentSaddled = body.isSaddled();
      boolean saddleChanged = lastSaddled == null || lastSaddled != currentSaddled;
      String lastName = customNameCache.get(id);
      String currentName = body.hasCustomName() ? body.getCustomName().getString() : "";
      if (lastName == null) {
         lastName = "";
      }

      boolean nameChanged = !lastName.equals(currentName);
      if (saddleChanged || nameChanged) {
         clearTextureCache(id);
         if (saddleChanged) {
            saddleStateCache.put(id, currentSaddled);
         }

         if (nameChanged) {
            customNameCache.put(id, currentName);
         }
      }
   }

   public boolean shouldRender(@NotNull T body, @NotNull Frustum frustum, double camX, double camY, double camZ) {
      if (!body.shouldRender(camX, camY, camZ)) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (body.getVehicle() != null && body.getVehicle() == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
            return false;
         } else if (body.noCulling) {
            return true;
         } else {
            AABB box = body.getBoundingBoxForCulling().inflate(0.5);
            if (box.hasNaN() || box.getSize() == 0.0 || frustum.isVisible(box)) {
               return true;
            } else if (body.isVehicle()) {
               return true;
            } else if (body.grip() != null && body.grip().shownWeight(1.0F) > 0.0F) {
               return true;
            } else {
               int[] last = OFFSCREEN_TICK.computeIfAbsent(body.getId(), id -> new int[]{Integer.MIN_VALUE});
               if (last[0] == body.tickCount) {
                  return false;
               } else if (!RigLod.due(body.tickCount, 3, body.getId())) {
                  return false;
               } else {
                  last[0] = body.tickCount;
                  return true;
               }
            }
         }
      }
   }

   public boolean shouldShowName(@NotNull T body) {
      return super.shouldShowName(body);
   }

   public void render(
      @NotNull T body, float entityYaw, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight
   ) {
      long renderClock = CLOCK_RENDER.start();
      DetachedBodies.drawn(body);
      countRender(body);
      this.shadowRadius = this.shadowPerWidth * body.getBbWidth();

      try {
         this.renderTimed(body, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      } finally {
         CLOCK_RENDER.end(renderClock);
      }
   }

   private static void countRender(FaunaBase body) {
      int frame = PerfClock.frameId();
      int[] slot = RENDER_FRAME.computeIfAbsent(body.getId(), id -> new int[]{Integer.MIN_VALUE});
      if (slot[0] == frame) {
         CLOCK_REPEAT.end(CLOCK_REPEAT.start());
         if (!repeatLogged) {
            repeatLogged = true;
            Logs.get()
               .debug(
                  "[PerfClock] a body is drawn a second time in one frame; the caller:",
                  new Throwable("second render of " + body.getName().getString() + " in frame " + frame)
               );
         }
      } else {
         slot[0] = frame;
         CLOCK_FIRST.end(CLOCK_FIRST.start());
      }
   }

   private void renderTimed(T body, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      long prologue = CLOCK_PROLOGUE.start();
      long epilogue = Long.MIN_VALUE;
      this.handleVisualStateChanges(body);
      NEXT_BINDING.set(body.animBindingKey());
      this.animatorFor(body).useRig(this.rigFor(body));
      RenderPassContext.beginExtraction(body.getId());
      RenderPassContext.setEntryPose(poseStack.last().pose());
      RiderMatrixDataflow.notifyRendered(body.getId());

      try {
         if (!body.isInvisible()) {
            poseStack.pushPose();
            float bodyScale = body.bodyScale();
            if (bodyScale != 1.0F) {
               poseStack.scale(bodyScale, bodyScale, bodyScale);
            }

            CLOCK_PROLOGUE.end(prologue);
            super.render(body, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            epilogue = CLOCK_EPILOGUE.start();
            this.renderWingTrails(body, poseStack, bufferSource);
            poseStack.popPose();
            return;
         }

         CLOCK_PROLOGUE.end(prologue);
      } finally {
         RenderPassContext.endExtraction();
         FaunaProceduralAnimator.clearCurrentModel();
         FaunaProceduralAnimator.clearRenderTransform();
         if (epilogue != Long.MIN_VALUE) {
            CLOCK_EPILOGUE.end(epilogue);
         }
      }
   }

   private void renderWingTrails(T body, PoseStack poseStack, MultiBufferSource bufferSource) {
      Vec3 leftTip = FaunaRenderer.WingTipPositionCache.get(body.getId(), "left");
      Vec3 rightTip = FaunaRenderer.WingTipPositionCache.get(body.getId(), "right");
      if (leftTip != null && rightTip != null) {
         if (body.getWingTrailManager() != null && body.animRig().vfx().wingTrails()) {
            body.getWingTrailManager().updateWingTips(leftTip, rightTip);
         }

         FaunaRenderer.WingTipPositionCache.clear(body.getId());
      }

      FaunaWingTrailManager manager = body.getWingTrailManager();
      if (manager != null) {
         FaunaWingTrail leftTrail = manager.getLeftWingTrail();
         FaunaWingTrail rightTrail = manager.getRightWingTrail();
         if (leftTrail != null) {
            FaunaWingTrailRenderer.render(leftTrail, bufferSource, poseStack.last());
         }

         if (rightTrail != null) {
            FaunaWingTrailRenderer.render(rightTrail, bufferSource, poseStack.last());
         }
      }
   }

   private static class HeadExtractionLayer<T extends FaunaBase> implements FaunaLayer<T>, BoneAudience {
      private final ThreadLocal<FaunaRenderer.HeadExtractionLayer.RiderSeat> riderSeat = new ThreadLocal<>();
      private final ThreadLocal<MuzzleConfig> muzzle = new ThreadLocal<>();
      private final ThreadLocal<Set<String>> spotBones = new ThreadLocal<>();

      @Override
      public void preRender(RenderContext<T> context) {
         T body = (T)context.animatable();
         String seatBone = RenderPassContext.isExtractionAllowed(body.getId()) && body.isVehicle()
            ? RiderAnimator.seat(body).attachBone(body.isSaddled())
            : null;
         FaunaRenderer.SeatStandIn standIn = seatBone != null && context.skeleton().getBoneOrNull(seatBone) == null
            ? FaunaRenderer.seatStandIn(body, seatBone)
            : null;
         this.riderSeat
            .set(
               seatBone == null
                  ? null
                  : (
                     standIn != null
                        ? new FaunaRenderer.HeadExtractionLayer.RiderSeat(standIn.parent(), standIn.pivot())
                        : new FaunaRenderer.HeadExtractionLayer.RiderSeat(seatBone, null)
                  )
            );
         OmniAttackHandler breath = body.componentRegistry.get(OmniAttackHandler.class);
         AttackDefinition def = breath != null ? breath.definition() : null;
         this.muzzle.set(def != null ? def.muzzle() : MuzzleConfig.DEFAULT);
         Set<String> wanted = body.animEvents().bonesNamed();
         Set<String> nose = NoseRule.of(body.speciesId(), context.skeleton().getBonesByName().keySet(), body.animRig().bones().nose());
         if (!nose.isEmpty()) {
            wanted = new LinkedHashSet<>(wanted);
            wanted.addAll(nose);
         }

         this.spotBones.set(wanted);
      }

      @Override
      public void wantedBones(RenderContext<?> context, Set<String> into) {
         Skeleton model = context.skeleton();
         FaunaBase body = (FaunaBase)context.animatable();
         into.addAll(BoneNames.matching(model, CarriedItemLayer.headKey(body), name -> CarriedItemLayer.isHead(body, name)));
         MuzzleConfig wanted = this.muzzle.get();
         if (wanted != null) {
            String bone = wanted.bone();
            into.addAll(BoneNames.matching(model, "muzzle:" + bone, name -> MuzzleAnchor.matches(name, bone)));
         }

         Set<String> spots = this.spotBones.get();
         if (spots != null) {
            into.addAll(spots);
         }

         FaunaRenderer.HeadExtractionLayer.RiderSeat seat = this.riderSeat.get();
         if (seat != null) {
            into.add(seat.bone());
         }
      }

      @Override
      public void renderForBone(@NotNull RenderContext<T> context, @NotNull Bone bone) {
         String boneName = bone.getName();
         T body = (T)context.animatable();
         if (CarriedItemLayer.isHead(body, boneName)) {
            PerEntityHeadMatrixExtractor.extractAndStore(body, bone, null);
         }

         MuzzleConfig wanted = this.muzzle.get();
         if (wanted != null && MuzzleAnchor.matches(boneName, wanted.bone())) {
            Vec3 pivot = PerEntityHeadMatrixExtractor.extractBoneWorldPosition(body, bone);
            Matrix4f muzzleFrame = BonePalettes.worldMatrix(body.getId(), boneName);
            Vec3 mouth = null;
            if (pivot != null && muzzleFrame != null) {
               Vector3f turned = MuzzleAnchor.rotatedOffset(muzzleFrame, new Vector3f(wanted.offsetX(), wanted.offsetY(), wanted.offsetZ()));
               mouth = pivot.add(turned.x(), turned.y(), turned.z());
            }

            if (mouth != null && mouth.distanceToSqr(body.position()) < 1024.0) {
               PerEntityHeadMatrixExtractor.storeMouthPosition(body, mouth, MuzzleAnchor.isExact(boneName, wanted.bone()), body.level().getGameTime());
            }
         }

         Set<String> spots = this.spotBones.get();
         if (spots != null && !spots.isEmpty() && spots.contains(boneName)) {
            Vec3 at = PerEntityHeadMatrixExtractor.extractBoneWorldPosition(body, bone);
            if (at != null && at.distanceToSqr(body.position()) < 1024.0) {
               BoneSpots.store(body.getId(), boneName, at.subtract(body.position()), body.level().getGameTime());
            }
         }

         FaunaRenderer.HeadExtractionLayer.RiderSeat target = this.riderSeat.get();
         if (target != null && boneName.equals(target.bone())) {
            boolean passAllowed = RenderPassContext.isExtractionAllowed(body.getId());
            if (passAllowed) {
               Matrix4f boneViewMatrix = new Matrix4f(context.poseStack().last().pose());
               Vector3f seatPivot = target.pivot();
               if (seatPivot != null) {
                  boneViewMatrix.translate(seatPivot.x() / 16.0F, seatPivot.y() / 16.0F, seatPivot.z() / 16.0F);
               } else {
                  boneViewMatrix.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
               }

               Vector4f boneViewPos4 = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F).mul(boneViewMatrix);
               double viewSpaceDistance = Math.sqrt(
                  boneViewPos4.x() * boneViewPos4.x() + boneViewPos4.y() * boneViewPos4.y() + boneViewPos4.z() * boneViewPos4.z()
               );
               boolean isMainPass = viewSpaceDistance < 80.0;
               Vec3 bodyPos = new Vec3(body.getX(), body.getY(), body.getZ());
               Vec3 seatOffset = BonePalettes.localOffset(body.getId(), boneName, seatPivot);
               Vec3 boneWorldPos = seatOffset == null ? null : seatOffset.add(bodyPos);
               if (boneWorldPos == null) {
                  return;
               }

               Matrix4f entryInverse = RenderPassContext.entryInverse();
               if (entryInverse != null) {
                  RiderMatrixDataflow.store(body.getId(), new Matrix4f(entryInverse).mul(boneViewMatrix));
               }

               if (isMainPass && RiderMatrixDataflow.tryLockForFrame(body.getId())) {
                  Vec3 offset = BonePalettes.localOffset(body.getId(), boneName, seatPivot);
                  if (offset != null) {
                     CameraBoneExtractor.store(body.getId(), offset.subtract(0.0, AttitudePass.shiftAt(body, context.partialTick()), 0.0));
                  }
               }
            }
         }
      }

      private record RiderSeat(String bone, @Nullable Vector3f pivot) {
      }
   }

   public static final class LayeredContext<T extends FaunaBase> extends RenderContext<T> {
      private int layer = -1;
      private RenderType vanillaChoice;

      LayeredContext(SkeletonRenderer<T> renderer) {
         super(renderer);
      }

      public int layer() {
         return this.layer;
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
         if (consumer == null && FaunaRenderTypes.isSpecies(renderType) && SpeciesBatches.deferring()) {
            consumer = SpeciesBatches.consumer(renderType, this.layer);
         }

         long start = FaunaRenderer.FLUSH.start();
         super.populate(animatable, skeleton, buffers, packedLight, partialTick, poseStack, renderType, consumer);
         FaunaRenderer.FLUSH.end(start);
         if (FaunaRenderTypes.isSpecies(this.renderType()) && !(this.vertexConsumer() instanceof LayeredConsumer)) {
            if (this.vertexConsumer() instanceof BufferBuilder builder) {
               this.setVertexConsumer(new LayeredConsumer(builder, this.layer));
            } else {
               this.layer = -1;
               this.setRenderType(this.vanillaChoice);
               this.setVertexConsumer(buffers.getBuffer(this.vanillaChoice));
            }
         }
      }
   }

   public record SeatStandIn(String parent, Vector3f pivot) {
   }

   private record Skin(ResourceLocation location, @Nullable String key) {
   }

   public static class WingTipPositionCache {
      private static final Map<Integer, Map<String, Vec3>> cache = new ConcurrentHashMap<>();

      public static void store(int bodyId, String boneName, Vec3 position) {
         cache.computeIfAbsent(bodyId, k -> new ConcurrentHashMap<>()).put(boneName, position);
      }

      @Nullable
      public static Vec3 get(int bodyId, String boneName) {
         Map<String, Vec3> bodyCache = cache.get(bodyId);
         return bodyCache != null ? bodyCache.get(boneName) : null;
      }

      public static void clear(int bodyId) {
         cache.remove(bodyId);
      }
   }
}

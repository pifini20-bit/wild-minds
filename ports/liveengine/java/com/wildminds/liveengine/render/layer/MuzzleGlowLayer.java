package com.wildminds.liveengine.render.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Set;
import com.wildminds.liveengine.compat.client.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.attack.client.render.BlendMode;
import com.wildminds.liveengine.attack.client.render.QuadSink;
import com.wildminds.liveengine.attack.client.render.RenderInput;
import com.wildminds.liveengine.attack.client.render.builtin.PixelQuadStrategy;
import com.wildminds.liveengine.attack.data.AttackDefinition;
import com.wildminds.liveengine.attack.data.MuzzleConfig;
import com.wildminds.liveengine.attack.data.color.PaletteLUT;
import com.wildminds.liveengine.attack.runtime.MuzzleAnchor;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.ranged.OmniAttackHandler;
import com.wildminds.liveengine.render.FaunaLayer;
import com.wildminds.liveengine.render.RenderContext;

public class MuzzleGlowLayer<T extends FaunaBase> implements FaunaLayer<T>, BoneAudience {
   private final ThreadLocal<MuzzleGlowLayer.Frame> frame = new ThreadLocal<>();

   @Override
   public void preRender(RenderContext<T> context) {
      this.frame.set(null);
      T body = (T)context.animatable();
      OmniAttackHandler breath = body.componentRegistry.get(OmniAttackHandler.class);
      AttackDefinition def = breath != null ? breath.definition() : null;
      if (def != null) {
         float glow = breath.phaseClock().glow();
         if (!(glow <= 0.0F)) {
            MuzzleConfig muzzle = def.muzzle();
            if (!muzzle.glow().isEmpty() || muzzle.hasTextureGlow()) {
               this.frame.set(new MuzzleGlowLayer.Frame(muzzle, glow));
            }
         }
      }
   }

   @Override
   public void wantedBones(RenderContext<?> context, Set<String> into) {
      MuzzleGlowLayer.Frame f = this.frame.get();
      if (f != null && !f.muzzle.glow().isEmpty()) {
         String wanted = f.muzzle.bone();
         into.addAll(BoneNames.matching(context.skeleton(), "muzzle:" + wanted, name -> MuzzleAnchor.matches(name, wanted)));
      }
   }

   @Override
   public void renderForBone(@NotNull RenderContext<T> context, @NotNull Bone bone) {
      MuzzleGlowLayer.Frame f = this.frame.get();
      if (f != null && !f.muzzle.glow().isEmpty()) {
         String wanted = f.muzzle.bone();
         if (MuzzleAnchor.matches(bone.getName(), wanted)) {
            boolean exact = MuzzleAnchor.isExact(bone.getName(), wanted);
            if (f.anchorPose == null || !f.anchorExact && exact) {
               PoseStack poseStack = context.poseStack();
               poseStack.pushPose();
               poseStack.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
               poseStack.translate(f.muzzle.offsetX(), f.muzzle.offsetY(), f.muzzle.offsetZ());
               f.anchorPose = new Matrix4f(poseStack.last().pose());
               f.anchorExact = exact;
               poseStack.popPose();
            }
         }
      }
   }

   @Override
   public void render(RenderContext<T> context) {
      MuzzleGlowLayer.Frame f = this.frame.get();
      if (f != null) {
         if (f.muzzle.hasTextureGlow()) {
            this.drawOverlay(context, f);
         }

         if (f.anchorPose != null && f.muzzle.glow().isPresent()) {
            this.drawSquares(context, f);
         }
      }
   }

   private void drawOverlay(RenderContext<T> context, MuzzleGlowLayer.Frame f) {
      RenderType renderType = net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentEmissive(f.muzzle.glowTexture().get());
      RenderType prevType = context.renderType();
      VertexConsumer prevBuffer = context.vertexConsumer();
      int prevLight = context.packedLight();
      float pr = context.red();
      float pg = context.green();
      float pb = context.blue();
      float pa = context.alpha();
      context.setColor(1.0F, 1.0F, 1.0F, f.muzzle.glowAlphaAt(f.glow));
      context.setRenderType(renderType);
      context.setVertexConsumer(context.multiBufferSource().getBuffer(renderType));
      context.setPackedLight(15728880);
      context.renderer().reRender(context);
      context.setRenderType(prevType);
      context.setVertexConsumer(prevBuffer);
      context.setPackedLight(prevLight);
      context.setColor(pr, pg, pb, pa);
   }

   private void drawSquares(final RenderContext<T> context, MuzzleGlowLayer.Frame f) {
      MuzzleConfig.Glow glow = f.muzzle.glow().get();
      Vector3f view = f.anchorPose.transformPosition(new Vector3f(0.0F, 0.0F, 0.0F));
      final PoseStack flat = new PoseStack();
      flat.translate(view.x(), view.y(), view.z());
      QuadSink sink = new QuadSink() {
         @Override
         public VertexConsumer getBuffer(RenderType type) {
            return context.multiBufferSource().getBuffer(type);
         }

         @Override
         public PoseStack poseStack() {
            return flat;
         }

         @Override
         public MultiBufferSource multiBufferSource() {
            return context.multiBufferSource();
         }
      };
      List<PaletteLUT.ColorBand> bands = glow.palette().bands();
      int n = bands.size();
      float outer = glow.sizeAt(f.glow);
      int packed = 15728880;
      int uLight = packed & 65535;
      int vLight = packed >> 16 & 65535;

      for (int k = n - 1; k >= 0; k--) {
         PaletteLUT.ColorBand band = bands.get(k);
         float size = outer * (k + 1) / n;
         float r = band.color().size() >= 3 ? band.color().get(0).intValue() / 255.0F : 1.0F;
         float g = band.color().size() >= 3 ? band.color().get(1).intValue() / 255.0F : 1.0F;
         float b = band.color().size() >= 3 ? band.color().get(2).intValue() / 255.0F : 1.0F;
         RenderInput input = new RenderInput(
            0.0F,
            0.0F,
            0.0F,
            size,
            1.0F,
            r,
            g,
            b,
            band.alpha() * f.glow,
            new Quaternionf(),
            BlendMode.ADDITIVE,
            uLight,
            vLight,
            null,
            null,
            new float[0],
            new float[0],
            ((FaunaBase)context.animatable()).getUUID(),
            ((FaunaBase)context.animatable()).level().getGameTime()
         );
         PixelQuadStrategy.INSTANCE.emit(sink, input);
      }
   }

   private static final class Frame {
      final MuzzleConfig muzzle;
      final float glow;
      Matrix4f anchorPose;
      boolean anchorExact;

      Frame(MuzzleConfig muzzle, float glow) {
         this.muzzle = muzzle;
         this.glow = glow;
      }
   }
}

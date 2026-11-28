package com.wildminds.liveengine.ride.touch;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import com.wildminds.liveengine.body.touch.TouchState;
import com.wildminds.liveengine.compat.Skins;
import com.wildminds.liveengine.interop.ForeignArms;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.event.HandRender;
import com.wildminds.liveengine.ride.render.ArmPose;

public final class TouchHandRenderer {
   private static final String CLIP_REACH = "liveengine_hand_out";
   private static final String CLIP_STROKE = "liveengine_pet";
   private static final String CLIP_BRUSH = "liveengine_brush";
   private static final String CLIP_PACK_BRUSH = "use_brush";
   public static final ArmPose POSE = new ArmPose(0.0F, 0.0F, 0.5F, 0.0F, -10.0F, -20.0F);
   public static final ArmPose STROKE_POSE = new ArmPose(-0.25F, -0.1F, 0.5F, 0.0F, -10.0F, -20.0F);
   private static final int STROKE_TICKS = 10;

   private TouchHandRenderer() {
   }

   public static void clientInit() {
      Objects.requireNonNull(TouchGestures.REACHING_POSE);
      ClientEvents.RENDER_HAND.register(TouchHandRenderer::onRenderHand);
      ClientEvents.CLIENT_TICK_END.register(TouchHandRenderer::onClientTick);
      CommonEvents.LEVEL_UNLOAD.register(TouchHandRenderer::onLevelUnload);
   }

   private static void onClientTick() {
      if (ForeignArms.animates()) {
         AbstractClientPlayer player = Minecraft.getInstance().player;
         TouchState.Gesture gesture = player == null ? TouchState.Gesture.NONE : TouchState.of(player);
         boolean empty = player != null && player.getMainHandItem().isEmpty();

         String clip = switch (gesture) {
            case REACH -> empty ? "liveengine_hand_out" : null;
            case STROKE -> empty ? "liveengine_pet" : null;
            case BRUSH -> empty ? null : (ForeignArms.knows("use_brush") ? "use_brush" : "liveengine_brush");
            case NONE -> null;
         };
         ForeignArms.clip(clip, InteractionHand.MAIN_HAND);
      }
   }

   public static boolean onRenderHand(HandRender event) {
      Minecraft mc = Minecraft.getInstance();
      AbstractClientPlayer player = mc.player;
      if (player == null) {
         return false;
      } else {
         float weight = TouchEase.step(player, event.getPartialTick());
         if (!(weight <= 0.0F) && !ForeignArms.animates()) {
            TouchState.Gesture gesture = TouchEase.kind(player.getUUID());
            if (event.getHand() != InteractionHand.MAIN_HAND) {
               return false;
            } else {
               ItemStack held = player.getItemInHand(event.getHand());
               if (gesture != TouchState.Gesture.BRUSH && !held.isEmpty()) {
                  return false;
               } else if (gesture == TouchState.Gesture.BRUSH && held.isEmpty()) {
                  return false;
               } else {
                  boolean right = player.getMainArm() == HumanoidArm.RIGHT;
                  HumanoidArm arm = right ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
                  PoseStack pose = event.getPoseStack();
                  pose.pushPose();
                  if (gesture == TouchState.Gesture.BRUSH) {
                     brush(mc, player, held, arm, pose, event, weight);
                  } else if (gesture == TouchState.Gesture.STROKE) {
                     float phase = (float)((Math.PI * 2) * (player.tickCount + event.getPartialTick()) / 20.0);
                     float wave = Mth.sin(phase);
                     reach(mc, player, arm, pose, event, weight, STROKE_POSE, 0.25F, 0.12F * wave, 25.0F + 10.0F * wave);
                  } else {
                     reach(mc, player, arm, pose, event, weight, POSE, 0.0F, 0.0F, 0.0F);
                  }

                  pose.popPose();
                  ForeignArms.want();
                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   private static void reach(
      Minecraft mc,
      AbstractClientPlayer player,
      HumanoidArm arm,
      PoseStack pose,
      HandRender event,
      float weight,
      ArmPose shape,
      float down,
      float along,
      float tip
   ) {
      if (mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
         float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
         pose.translate(side * (0.64F + shape.x * weight), -0.6F + (shape.y - down) * weight, -0.72F - (shape.z + along) * weight);
         pose.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
         RenderSystem.setShaderTexture(0, Skins.texture(player));
         pose.translate(side * -1.0F, 3.6F, 3.5F);
         pose.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
         pose.mulPose(Axis.XP.rotationDegrees(200.0F));
         pose.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
         pose.translate(side * 5.6F, 0.0F, 0.0F);
         pose.mulPose(Axis.YP.rotationDegrees(side * shape.yaw * weight));
         pose.mulPose(Axis.XP.rotationDegrees((shape.pitch + tip) * weight));
         pose.mulPose(Axis.ZP.rotationDegrees(side * shape.roll * weight));
         if (arm == HumanoidArm.RIGHT) {
            renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
         } else {
            renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
         }
      }
   }

   private static void brush(Minecraft mc, AbstractClientPlayer player, ItemStack held, HumanoidArm arm, PoseStack pose, HandRender event, float weight) {
      int side = arm == HumanoidArm.RIGHT ? 1 : -1;
      pose.translate(side * 0.56F, -0.52F, -0.72F);
      float f = (float)(9L - player.level().getGameTime() % 10L);
      float f1 = f - event.getPartialTick() + 1.0F;
      float f2 = 1.0F - f1 / 10.0F;
      float f7 = -15.0F + 75.0F * Mth.cos(f2 * 2.0F * (float) Math.PI);
      if (arm != HumanoidArm.RIGHT) {
         pose.translate(0.1 * weight, 0.83 * weight, 0.35 * weight);
         pose.mulPose(Axis.XP.rotationDegrees(-80.0F * weight));
         pose.mulPose(Axis.YP.rotationDegrees(-90.0F * weight));
         pose.mulPose(Axis.XP.rotationDegrees(f7 * weight));
         pose.translate(-0.3 * weight, 0.22 * weight, 0.35 * weight);
      } else {
         pose.translate(-0.25 * weight, 0.22 * weight, 0.35 * weight);
         pose.mulPose(Axis.XP.rotationDegrees(-80.0F * weight));
         pose.mulPose(Axis.YP.rotationDegrees(90.0F * weight));
         pose.mulPose(Axis.XP.rotationDegrees(f7 * weight));
      }

      mc.getEntityRenderDispatcher()
         .getItemInHandRenderer()
         .renderItem(
            player,
            held,
            arm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
            arm != HumanoidArm.RIGHT,
            pose,
            event.getMultiBufferSource(),
            event.getPackedLight()
         );
   }

   public static void onLevelUnload(LevelAccessor level) {
      if (level.isClientSide()) {
         TouchGestures.clear();
         HandHold.clear();
      }
   }
}

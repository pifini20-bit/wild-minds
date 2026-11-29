package com.wildminds.liveengine.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import com.wildminds.liveengine.compat.client.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.wildminds.liveengine.ride.render.RiderPosedModel;

@Mixin({ElytraLayer.class})
public abstract class ElytraLayerRiderMixin {
   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
         shift = Shift.AFTER
      )}
   )
   private void liberanimalium$onTheBack(
      PoseStack poseStack,
      MultiBufferSource buffers,
      int light,
      LivingEntity entity,
      float limbSwing,
      float limbSwingAmount,
      float partialTick,
      float ageInTicks,
      float netHeadYaw,
      float headPitch,
      CallbackInfo ci
   ) {
      EntityModel<? extends LivingEntity> model = ((ElytraLayer)(Object)this).getParentModel();
      if (model instanceof RiderPosedModel posed && posed.liberanimalium$riderPosed() && model instanceof HumanoidModel<?> humanoid) {
         humanoid.body.translateAndRotate(poseStack);
      }
   }
}

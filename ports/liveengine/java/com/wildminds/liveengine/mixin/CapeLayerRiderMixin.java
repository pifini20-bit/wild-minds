package com.wildminds.liveengine.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import com.wildminds.liveengine.compat.client.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.wildminds.liveengine.ride.render.RiderPosedModel;

@Mixin({CapeLayer.class})
public abstract class CapeLayerRiderMixin {
   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V"},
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
      AbstractClientPlayer player,
      float limbSwing,
      float limbSwingAmount,
      float partialTick,
      float ageInTicks,
      float netHeadYaw,
      float headPitch,
      CallbackInfo ci
   ) {
      PlayerModel<AbstractClientPlayer> model = (PlayerModel<AbstractClientPlayer>)((CapeLayer)(Object)this).getParentModel();
      if (model instanceof RiderPosedModel posed && posed.liberanimalium$riderPosed()) {
         model.body.translateAndRotate(poseStack);
      }
   }

   @Redirect(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/AbstractClientPlayer;isCrouching()Z"
      ),
      require = 0
   )
   private boolean liberanimalium$noCrouchUnderAPose(AbstractClientPlayer player) {
      PlayerModel<AbstractClientPlayer> model = (PlayerModel<AbstractClientPlayer>)((CapeLayer)(Object)this).getParentModel();
      return model instanceof RiderPosedModel posed && posed.liberanimalium$riderPosed() ? false : player.isCrouching();
   }
}

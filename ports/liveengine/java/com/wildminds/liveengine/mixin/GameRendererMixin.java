package com.wildminds.liveengine.mixin;

import com.mojang.math.Axis;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.wildminds.liveengine.ride.flight.rotation.FaunaCameraState;

@Mixin({GameRenderer.class})
public class GameRendererMixin {
   @Redirect(
      method = {"renderLevel"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;",
         ordinal = 2
      )
   )
   private Quaternionf liberanimalium$cameraRollRedirect(Axis axis, float angle) {
      Quaternionf viewQuat = FaunaCameraState.getOrientationConjugate();
      return viewQuat != null ? viewQuat : axis.rotationDegrees(angle);
   }

   @Redirect(
      method = {"renderLevel"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;",
         ordinal = 3
      )
   )
   private Quaternionf liberanimalium$cameraPitchRedirect(Axis axis, float angle) {
      return FaunaCameraState.hasOrientationQuaternion() ? new Quaternionf() : axis.rotationDegrees(angle);
   }

   @Redirect(
      method = {"renderLevel"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;",
         ordinal = 4
      )
   )
   private Quaternionf liberanimalium$cameraYawRedirect(Axis axis, float angle) {
      return FaunaCameraState.hasOrientationQuaternion() ? new Quaternionf() : axis.rotationDegrees(angle);
   }
}

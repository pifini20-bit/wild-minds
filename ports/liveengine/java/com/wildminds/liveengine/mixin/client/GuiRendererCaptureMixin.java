package com.wildminds.liveengine.mixin.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.Projection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.wildminds.liveengine.compat.client.GuiCapture;

/** A GUI capture's renderer draws into the capture's target, with the capture's GUI size as its projection. */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererCaptureMixin {
   @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;mainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
   private RenderTarget liveengine$target(GameRenderer gameRenderer) {
      return GuiCapture.capturing(this) ? GuiCapture.target() : gameRenderer.mainRenderTarget();
   }

   @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupOrtho(FFFFZ)V"))
   private void liveengine$projection(Projection projection, float near, float far, float width, float height, boolean invertY) {
      if (GuiCapture.capturing(this)) {
         projection.setupOrtho(near, far, GuiCapture.width(), GuiCapture.height(), invertY);
      } else {
         projection.setupOrtho(near, far, width, height, invertY);
      }
   }
}

package com.otectus.immersivesmithing.mixin.client;

import com.otectus.immersivesmithing.client.work.FocusController;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No first-person hands while a work view owns the camera (Forge's RenderHandEvent on 1.20.1). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true, require = 0)
    private void immersive_smithing$noHands(CameraRenderState camera, float partialTick, Matrix4fc projection, CallbackInfo ci) {
        if (FocusController.overridesView()) ci.cancel();
    }
}

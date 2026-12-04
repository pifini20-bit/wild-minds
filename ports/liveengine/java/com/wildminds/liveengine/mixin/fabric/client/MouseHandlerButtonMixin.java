package com.wildminds.liveengine.mixin.fabric.client;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;
import com.wildminds.liveengine.platform.fabric.FabricClientBridge;

/**
 * Forge's InputEvent.MouseButton.Pre (the engine's ClientEvents.MOUSE_BUTTON): posted in MouseHandler.onPress for the
 * game's window once the pressed button is noted, before the game (overlay, global keys, screen or world) handles it.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerButtonMixin {
   @Inject(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0))
   private void liveengine$button(long handle, MouseButtonInfo raw, int action, CallbackInfo ci, @Local(ordinal = 1) MouseButtonInfo button) {
      FabricClientBridge.mouseButton(button.button(), action, button.modifiers());
   }
}

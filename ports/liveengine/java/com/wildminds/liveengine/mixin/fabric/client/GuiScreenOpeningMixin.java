package com.wildminds.liveengine.mixin.fabric.client;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;
import com.wildminds.liveengine.platform.fabric.FabricClientBridge;

/**
 * Forge's ScreenEvent.Opening (the engine's ClientEvents.SCREEN_OPENING): posted as a screen is set, once the game has
 * chosen it (the title or death screen for none), for screens only, not for going back to the game.
 */
@Mixin(Gui.class)
public abstract class GuiScreenOpeningMixin {
   @Inject(method = "setScreen", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;screen:Lnet/minecraft/client/gui/screens/Screen;", opcode = org.objectweb.asm.Opcodes.PUTFIELD))
   private void liveengine$opening(Screen original, CallbackInfo ci, @Local(argsOnly = true) Screen screen) {
      if (screen != null) {
         FabricClientBridge.screenOpening(screen);
      }
   }
}

package com.wildminds.liveengine.mixin.fabric.client;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.wildminds.liveengine.platform.fabric.FabricClientBridge;

/**
 * Forge's InputEvent.Key (the engine's ClientEvents.KEY): posted at the end of KeyboardHandler.keyPress for the game's
 * window, after the game handled the key (Forge put it there; a key a screen took returns before it).
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerKeyMixin {
   @Inject(method = "keyPress", at = @At("TAIL"))
   private void liveengine$key(long handle, int action, KeyEvent event, CallbackInfo ci) {
      if (handle == Minecraft.getInstance().getWindow().handle()) {
         FabricClientBridge.key(event.key(), event.scancode(), action, event.modifiers());
      }
   }
}

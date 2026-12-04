package com.wildminds.liveengine.mixin.fabric.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.objectweb.asm.Opcodes;
import com.wildminds.liveengine.platform.event.CommonEvents;

/**
 * CommonEvents.LEVEL_UNLOAD for the client level (Forge: LevelEvent.Unload, posted by Minecraft.setLevel and clearLevel for
 * the level being let go). Fabric has no client unload event, so it is fired wherever Minecraft drops its level.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftLevelUnloadMixin {
   @Shadow
   public @Nullable ClientLevel level;

   @Inject(
      method = {"setLevel", "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", "clearClientLevel"},
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;level:Lnet/minecraft/client/multiplayer/ClientLevel;", opcode = Opcodes.PUTFIELD)
   )
   private void liveengine$unloadLevel(CallbackInfo ci) {
      if (this.level != null) {
         for (java.util.function.Consumer<net.minecraft.world.level.LevelAccessor> l : CommonEvents.LEVEL_UNLOAD.all()) {
            l.accept(this.level);
         }
      }
   }
}

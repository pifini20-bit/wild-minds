package com.wildminds.liveengine.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.wildminds.liveengine.body.grip.Grip;

@Mixin({ServerLevel.class})
public abstract class ServerLevelHeldMixin {
   @Inject(
      method = {"tickNonPassenger"},
      at = {@At("TAIL")}
   )
   private void liberanimalium$pinHeld(Entity entity, CallbackInfo ci) {
      Grip.pin(entity);
   }
}

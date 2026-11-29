package com.wildminds.liveengine.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.wildminds.liveengine.chassis.FaunaBase;

@Mixin({Entity.class})
public abstract class RiderWallMixin {
   @Inject(
      method = {"isInWall"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void liberanimalium$riderIsNotInWall(CallbackInfoReturnable<Boolean> cir) {
      if (((Entity)(Object)this).getVehicle() instanceof FaunaBase) {
         cir.setReturnValue(false);
      }
   }
}

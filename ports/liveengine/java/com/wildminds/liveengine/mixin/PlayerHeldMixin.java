package com.wildminds.liveengine.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.wildminds.liveengine.body.grip.Grip;

@Mixin({Player.class})
public abstract class PlayerHeldMixin {
   @Inject(
      method = {"tick"},
      at = {@At("TAIL")}
   )
   private void liberanimalium$heldPassesThrough(CallbackInfo ci) {
      Player self = (Player)(Object)this;
      if (Grip.held(self)) {
         self.noPhysics = true;
      }
   }
}

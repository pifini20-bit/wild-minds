package com.wildminds.liveengine.mixin.fabric;

import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.wildminds.liveengine.platform.event.CommonEvents;

/** CommonEvents.ANIMAL_TAMED (Forge: AnimalTameEvent). */
@Mixin(TamableAnimal.class)
public abstract class TamableAnimalMixin {
   @Inject(method = "tame", at = @At("TAIL"))
   private void liveengine$tamed(Player player, CallbackInfo ci) {
      for (CommonEvents.AnimalTamed l : CommonEvents.ANIMAL_TAMED.all()) {
         l.onTamed((TamableAnimal) (Object) this, player);
      }
   }
}

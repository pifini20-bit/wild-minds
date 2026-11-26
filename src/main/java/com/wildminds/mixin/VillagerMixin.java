package com.wildminds.mixin;

import com.wildminds.villager.Gifts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After a villager's brain has had its step: a gift it holds stays in its hand (Gifts.keepInHand). */
@Mixin(Villager.class)
public abstract class VillagerMixin {
   @Inject(method = "customServerAiStep", at = @At("TAIL"))
   private void wildminds$keepGift(ServerLevel level, CallbackInfo ci) {
      Gifts.keepInHand((Villager)(Object)this);
   }
}

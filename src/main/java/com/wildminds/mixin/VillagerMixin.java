package com.wildminds.mixin;

import com.wildminds.job.Jobs;
import com.wildminds.villager.Gifts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * After a villager's brain has had its step: a gift it holds stays in its hand (Gifts.keepInHand). While its brain is
 * made, which villager it is for is known (Jobs: its job limit is its own).
 */
@Mixin(Villager.class)
public abstract class VillagerMixin {
   @Inject(method = "makeBrain", at = @At("HEAD"))
   private void wildminds$building(CallbackInfoReturnable<?> cir) {
      Jobs.building((Villager)(Object)this);
   }

   @Inject(method = "makeBrain", at = @At("RETURN"))
   private void wildminds$built(CallbackInfoReturnable<?> cir) {
      Jobs.building(null);
   }

   @Inject(method = "refreshBrain", at = @At("HEAD"))
   private void wildminds$rebuilding(ServerLevel level, CallbackInfo ci) {
      Jobs.building((Villager)(Object)this);
   }

   @Inject(method = "refreshBrain", at = @At("RETURN"))
   private void wildminds$rebuilt(ServerLevel level, CallbackInfo ci) {
      Jobs.building(null);
   }

   @Inject(method = "customServerAiStep", at = @At("TAIL"))
   private void wildminds$keepGift(ServerLevel level, CallbackInfo ci) {
      if ((Object)this instanceof com.wildminds.folk.WildFolk folk) {
         Gifts.keepInHand(folk);
      }
   }
}

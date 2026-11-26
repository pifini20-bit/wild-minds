package com.wildminds.mixin;

import com.wildminds.job.Workshop;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.ShowTradesToPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A villager at work at its workstation holds up what it is making, not its wares: the game's showing of its trades to
 * a player near (who holds emeralds) waits until it has finished.
 */
@Mixin(ShowTradesToPlayer.class)
public abstract class ShowTradesToPlayerMixin {
   @Inject(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;)Z",
      at = @At("HEAD"), cancellable = true)
   private void wildminds$notAtWork(ServerLevel level, Villager v, CallbackInfoReturnable<Boolean> cir) {
      if (Workshop.atBench(v)) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "canStillUse(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;J)Z",
      at = @At("HEAD"), cancellable = true)
   private void wildminds$stopAtWork(ServerLevel level, Villager v, long time, CallbackInfoReturnable<Boolean> cir) {
      if (Workshop.atBench(v)) {
         cir.setReturnValue(false);
      }
   }
}

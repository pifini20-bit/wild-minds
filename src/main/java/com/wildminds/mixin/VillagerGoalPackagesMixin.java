package com.wildminds.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.wildminds.Config;
import com.wildminds.villager.People;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.VillagerGoalPackages;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Villagers in "people" mode (People): their brain's packages, as the game makes them for each villager, get a person's
 * behaviours (core: looking back, greeting, personal space, wariness; idle and meeting: conversation), and their panic
 * becomes seeking safety. In "vanilla" mode nothing is changed.
 */
@Mixin(VillagerGoalPackages.class)
public abstract class VillagerGoalPackagesMixin {
   @Inject(method = "getCorePackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$core(Holder<VillagerProfession> profession, float speed,
      CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (Config.get.people()) {
         cir.setReturnValue(People.core(cir.getReturnValue()));
      }
   }

   @Inject(method = "getIdlePackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$idle(float speed, CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (Config.get.people()) {
         cir.setReturnValue(People.social(cir.getReturnValue()));
      }
   }

   @Inject(method = "getMeetPackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$meet(float speed, CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (Config.get.people()) {
         cir.setReturnValue(People.social(cir.getReturnValue()));
      }
   }

   @Inject(method = "getPanicPackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$panic(float speed, CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (Config.get.people() && Config.get.villagers.seekSafety) {
         cir.setReturnValue(People.panic(speed));
      }
   }
}

package com.wildminds.mixin;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.wildminds.Config;
import com.wildminds.job.Jobs;
import com.wildminds.villager.People;
import java.util.function.Predicate;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.VillagerGoalPackages;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Villagers in "people" mode (People): their brain's packages, as the game makes them for each villager, get a person's
 * behaviours (core: looking back, greeting, personal space, wariness; idle and meeting: conversation), and their panic
 * becomes seeking safety. In "vanilla" mode nothing is changed. In either mode, they make things at work (Craft, Jobs),
 * and a villager looking for work passes over trades already full near it (the job limit).
 */
@Mixin(VillagerGoalPackages.class)
public abstract class VillagerGoalPackagesMixin {
   /** Whether the brain being made is one of the Wild Folk's: the game's own villagers keep the game's brain. */
   private static boolean wildminds$folk() {
      return com.wildminds.folk.Folk.is(Jobs.buildingFor());
   }

   @Inject(method = "getCorePackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$core(Holder<VillagerProfession> profession, float speed,
      CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (wildminds$folk() && Config.get.people()) {
         cir.setReturnValue(com.wildminds.folk.Ways.core(People.core(cir.getReturnValue())));
      }
   }

   @Inject(method = "getIdlePackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$idle(float speed, CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (!wildminds$folk()) {
         return;
      }

      var made = cir.getReturnValue();
      if (Config.get.people()) {
         made = People.social(made);
      }

      cir.setReturnValue(com.wildminds.folk.Ways.idle(Jobs.idle(made)));
   }

   @Inject(method = "getWorkPackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$work(Holder<VillagerProfession> profession, float speed,
      CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (wildminds$folk()) {
         cir.setReturnValue(Jobs.work(cir.getReturnValue()));
      }
   }

   /** The job site a villager looks for: not one of a trade already full near it. */
   @ModifyArg(method = "getCorePackage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/behavior/AcquirePoi;create(Ljava/util/function/Predicate;Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;ZLjava/util/Optional;Ljava/util/function/BiPredicate;)Lnet/minecraft/world/entity/ai/behavior/BehaviorControl;"), index = 0)
   private static Predicate<Holder<PoiType>> wildminds$jobLimit(Predicate<Holder<PoiType>> sites) {
      // (the champion's and the musician's trades are the Wild Folk's alone)
      return wildminds$folk() ? Jobs.limited(sites) : h -> sites.test(h) && !h.is(com.wildminds.job.Workstations.CHAMPION.identifier()) && !h.is(com.wildminds.job.Workstations.MUSICIAN.identifier());
   }

   @Inject(method = "getMeetPackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$meet(float speed, CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (wildminds$folk()) {
         cir.setReturnValue(com.wildminds.folk.Ways.meet(Config.get.people() ? People.social(cir.getReturnValue()) : cir.getReturnValue()));
      }
   }

   @Inject(method = "getPanicPackage", at = @At("RETURN"), cancellable = true)
   private static void wildminds$panic(float speed, CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
      if (wildminds$folk() && com.wildminds.folk.Champions.is(Jobs.buildingFor())) {
         // (a champion doesn't run: it stands, and fights (Champions))
         cir.setReturnValue(com.google.common.collect.ImmutableList.of(Pair.of(0, net.minecraft.world.entity.ai.behavior.VillagerCalmDown.create())));
         return;
      }

      if (wildminds$folk() && Config.get.people() && Config.get.villagers.seekSafety) {
         cir.setReturnValue(People.panic(speed));
      }
   }

   /** The Wild Folk seek out one another (to talk, to court, to play), where the game's villagers seek villagers. */
   @ModifyArg(method = {"getIdlePackage", "getPlayPackage"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/behavior/InteractWith;of(Lnet/minecraft/world/entity/EntityType;ILnet/minecraft/world/entity/ai/memory/MemoryModuleType;FI)Lnet/minecraft/world/entity/ai/behavior/BehaviorControl;"), index = 0, require = 0)
   private static net.minecraft.world.entity.EntityType<?> wildminds$folkSeekFolk(net.minecraft.world.entity.EntityType<?> type) {
      return wildminds$folk() && type == net.minecraft.world.entity.EntityTypes.VILLAGER ? com.wildminds.folk.Folk.WILD_FOLK : type;
   }

   @ModifyArg(method = {"getIdlePackage", "getPlayPackage"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/behavior/InteractWith;of(Lnet/minecraft/world/entity/EntityType;ILjava/util/function/Predicate;Ljava/util/function/Predicate;Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;FI)Lnet/minecraft/world/entity/ai/behavior/BehaviorControl;"), index = 0, require = 0)
   private static net.minecraft.world.entity.EntityType<?> wildminds$folkCourtFolk(net.minecraft.world.entity.EntityType<?> type) {
      return wildminds$folk() && type == net.minecraft.world.entity.EntityTypes.VILLAGER ? com.wildminds.folk.Folk.WILD_FOLK : type;
   }
}

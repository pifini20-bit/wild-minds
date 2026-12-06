package com.wildminds.mixin;

import com.wildminds.folk.Folk;
import com.wildminds.folk.WildFolk;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.VillagerMakeLove;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Two of the Wild Folk may make a family together, as two of the game's villagers may (and only with one another). */
@Mixin(VillagerMakeLove.class)
public abstract class VillagerMakeLoveMixin {
   @Inject(method = "isBreedingPossible", at = @At("HEAD"), cancellable = true)
   private void wildminds$folk(Villager body, CallbackInfoReturnable<Boolean> cir) {
      if (body instanceof WildFolk) {
         var brain = body.getBrain();
         var target = brain.getMemory(MemoryModuleType.BREED_TARGET).filter(Folk::is);
         cir.setReturnValue(target.isPresent() && BehaviorUtils.targetIsValid(brain, MemoryModuleType.BREED_TARGET, Folk.WILD_FOLK) && body.canBreed()
            && target.get().canBreed());
      }
   }
}

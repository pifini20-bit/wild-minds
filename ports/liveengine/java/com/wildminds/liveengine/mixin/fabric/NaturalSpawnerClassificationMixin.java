package com.wildminds.liveengine.mixin.fabric;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.wildminds.liveengine.chassis.FaunaBase;

/** Forge's getClassification(true): the mob caps count an entity by what it says, not by its type's category. */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerClassificationMixin {
   @WrapOperation(
      method = "createState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;getCategory()Lnet/minecraft/world/entity/MobCategory;")
   )
   private static MobCategory liveengine$classification(EntityType<?> type, Operation<MobCategory> original, @Local Entity entity) {
      return entity instanceof FaunaBase body ? body.getClassification(true) : original.call(type);
   }
}

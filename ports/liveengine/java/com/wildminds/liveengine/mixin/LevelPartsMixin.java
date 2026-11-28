package com.wildminds.liveengine.mixin;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.wildminds.liveengine.body.PartIndex;
import com.wildminds.liveengine.body.PartIndexed;
import com.wildminds.liveengine.platform.part.PartBody;

/**
 * Each level keeps an index of the bodies with parts in it, and its entity searches find their parts (Forge's levels
 * find {@code PartEntity}s through {@code getPartEntities()}; vanilla's only the Ender Dragon's).
 */
@Mixin(Level.class)
public abstract class LevelPartsMixin implements PartIndexed {
   @Unique
   private final PartIndex liberanimalium$parts = new PartIndex();

   @Override
   public PartIndex liberanimalium$partIndex() {
      return this.liberanimalium$parts;
   }

   @Inject(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;", at = @At("RETURN"))
   private void liberanimalium$partsNear(Entity except, AABB box, Predicate<? super Entity> predicate, CallbackInfoReturnable<List<Entity>> cir) {
      List<Entity> out = cir.getReturnValue();
      for (PartBody<?> part : this.liberanimalium$parts.partsNear(box)) {
         if (part != except && part.getParent() != except && part.getBoundingBox().intersects(box) && predicate.test(part)) {
            out.add(part);
         }
      }
   }

   @Inject(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V", at = @At("RETURN"))
   private <T extends Entity> void liberanimalium$partsNearTyped(EntityTypeTest<Entity, T> test, AABB box, Predicate<? super T> predicate, List<? super T> out, int max,
      CallbackInfo ci) {
      for (PartBody<?> part : this.liberanimalium$parts.partsNear(box)) {
         if (out.size() >= max) {
            return;
         }
         T typed = test.tryCast(part);
         if (typed != null && part.getBoundingBox().intersects(box) && predicate.test(typed)) {
            out.add(typed);
         }
      }
   }
}

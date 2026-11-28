package com.wildminds.liveengine.mixin;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.wildminds.liveengine.body.PartIndex;
import com.wildminds.liveengine.body.PartIndexed;

@Mixin({Level.class})
public abstract class LevelPartsMixin implements PartIndexed {
   @Unique
   private final PartIndex liberanimalium$parts = new PartIndex();

   @Override
   public PartIndex liberanimalium$partIndex() {
      return this.liberanimalium$parts;
   }

   @Redirect(
      method = {"getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;",
         remap = false
      )
   )
   private Collection<PartEntity<?>> liberanimalium$partsNear(Level level, Entity entity, AABB box, Predicate<? super Entity> predicate) {
      return this.liberanimalium$parts.near(box, level.getPartEntities());
   }

   @Redirect(
      method = {"getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;",
         remap = false
      )
   )
   private <T extends Entity> Collection<PartEntity<?>> liberanimalium$partsNearTyped(
      Level level, EntityTypeTest<Entity, T> test, AABB box, Predicate<? super T> predicate, List<? super T> out, int max
   ) {
      return this.liberanimalium$parts.near(box, level.getPartEntities());
   }
}

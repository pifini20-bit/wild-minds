package com.wildminds.liveengine.platform.part;

import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;

public abstract class PartBody<T extends Entity> extends PartEntity<T> {
   protected PartBody(T parent) {
      super(parent);
   }

   static boolean isPart(Entity entity) {
      return entity instanceof PartEntity;
   }

   static Entity parentOf(Entity part) {
      return ((PartEntity)part).getParent();
   }

   static boolean isMultipart(Entity entity) {
      return entity instanceof com.wildminds.liveengine.body.PartIndex.Holder;
   }

   @Nullable
   static Entity[] partsOf(Entity entity) {
      return entity instanceof com.wildminds.liveengine.body.PartIndex.Holder holder ? holder.parts() : null;
   }
}

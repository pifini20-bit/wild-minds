package com.wildminds.liveengine.platform.part;

import net.minecraft.world.entity.Entity;

/**
 * A part of a bigger entity's body (Forge's {@code PartEntity}, which Fabric lacks): an entity of its parent's type in its
 * parent's level, never saved or sent on its own. Level searches find parts through the level's part index
 * ({@code mixin/LevelPartsMixin}).
 */
public abstract class PartEntity<T extends Entity> extends Entity {
   private final T parent;

   protected PartEntity(T parent) {
      super(parent.getType(), parent.level());
      this.parent = parent;
   }

   public T getParent() {
      return this.parent;
   }
}

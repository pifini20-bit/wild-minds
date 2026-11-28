package com.wildminds.liveengine.platform.part;

import net.minecraft.world.entity.Entity;

/**
 * A part of a bigger entity's body (Forge's {@code PartEntity}): the NeoForge shim's, so a body's {@code getParts()}
 * overrides the shim's entity extension. Level searches find parts through the level's part index
 * ({@code mixin/LevelPartsMixin}).
 */
public abstract class PartEntity<T extends Entity> extends com.wildminds.port.neoforged.neoforge.entity.PartEntity<T> {
   protected PartEntity(T parent) {
      super(parent);
   }
}

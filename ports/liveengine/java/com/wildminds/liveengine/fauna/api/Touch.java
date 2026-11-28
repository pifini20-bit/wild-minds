package com.wildminds.liveengine.fauna.api;

import java.util.UUID;
import net.minecraft.world.phys.Vec3;

public record Touch(UUID sourceId, Kind kind, Vec3 position, long tick, int heldTicks, boolean fits, Touch.Hand hand) {
   public Touch(UUID sourceId, Kind kind, Vec3 position, long tick, int heldTicks, boolean fits) {
      this(sourceId, kind, position, tick, heldTicks, fits, Touch.Hand.CLICK);
   }

   public static enum Hand {
      CLICK,
      HELD_OUT,
      STROKE;
   }
}

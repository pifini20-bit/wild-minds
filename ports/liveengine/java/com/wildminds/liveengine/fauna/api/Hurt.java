package com.wildminds.liveengine.fauna.api;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

public record Hurt(@Nullable UUID attackerId, Kind kind, Vec3 position, float amount, long tick, @Nullable UUID markId) {
   public Hurt(@Nullable UUID attackerId, Kind kind, Vec3 position, float amount, long tick) {
      this(attackerId, kind, position, amount, tick, null);
   }

   public boolean hasAttacker() {
      return this.attackerId != null;
   }

   public boolean meantFor(UUID id) {
      return this.markId == null || this.markId.equals(id);
   }
}

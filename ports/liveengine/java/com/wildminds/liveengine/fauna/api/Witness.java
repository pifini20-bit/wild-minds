package com.wildminds.liveengine.fauna.api;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

public record Witness(UUID victimId, @Nullable UUID attackerId, Kind attackerKind, Vec3 position, float severity, long tick, @Nullable UUID markId) {
   public Witness(UUID victimId, @Nullable UUID attackerId, Kind attackerKind, Vec3 position, float severity, long tick) {
      this(victimId, attackerId, attackerKind, position, severity, tick, null);
   }

   public boolean hasAttacker() {
      return this.attackerId != null;
   }

   public boolean meant() {
      return this.markId == null || this.markId.equals(this.victimId);
   }
}

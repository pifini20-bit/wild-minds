package com.wildminds.liveengine.fauna.know;

import net.minecraft.world.phys.Vec3;

public final class DriftEstimator implements PositionEstimator {
   public static final DriftEstimator INSTANCE = new DriftEstimator();

   private DriftEstimator() {
   }

   @Override
   public Vec3 estimate(Representation rep, long now, float sightRadius) {
      long since = rep.visible() ? rep.sinceLook(now) : rep.age(now);
      long lead = Math.min(since, 40L);
      Vec3 velocity = rep.lastVelocity();
      double dx = velocity.x * lead;
      double dy = velocity.y * lead;
      double dz = velocity.z * lead;
      double lengthSqr = dx * dx + dy * dy + dz * dz;
      if (lengthSqr <= 0.0) {
         return rep.lastKnownPos();
      } else {
         if (lengthSqr > (double)sightRadius * sightRadius) {
            double scale = sightRadius / Math.sqrt(lengthSqr);
            dx *= scale;
            dy *= scale;
            dz *= scale;
         }

         return rep.lastKnownPos().add(dx, dy, dz);
      }
   }
}

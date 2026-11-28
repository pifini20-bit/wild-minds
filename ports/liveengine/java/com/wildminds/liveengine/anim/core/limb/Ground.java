package com.wildminds.liveengine.anim.core.limb;

import com.wildminds.liveengine.anim.core.math.Vec3;

public interface Ground {
   double PROBE_UNDER = 0.01;
   double EDGE_RESOLUTION = 0.0625;

   Vec3 along(Vec3 var1, Vec3 var2);

   boolean inside(double var1, double var3, double var5);

   double surfaceAbove(double var1, double var3, double var5, double var7);

   default double column(double x, double z, double top, double down) {
      Vec3 hit = this.along(new Vec3(x, top, z), new Vec3(x, top - down, z));
      return hit == null ? Double.NaN : hit.y;
   }

   default double probe(double x, double z, double startY, double upMax, double down) {
      double under = startY - 0.01;
      if (this.inside(x, under, z)) {
         return upMax > 0.0 ? this.surfaceAbove(x, z, under, upMax) : Double.NaN;
      } else {
         return this.column(x, z, startY, down);
      }
   }

   default boolean missedHigh(double x, double z, double startY) {
      return this.inside(x, startY - 0.01, z);
   }

   default double edge(double x0, double z0, double x1, double z1, double surfaceY) {
      double y = surfaceY - 0.01;
      if (this.inside(x0, y, z0) && !this.inside(x1, y, z1)) {
         double length = Math.hypot(x1 - x0, z1 - z0);
         double lo = 0.0;
         double hi = 1.0;
         double resolution = length > 0.0625 ? 0.0625 / length : 1.0;

         while (hi - lo > resolution) {
            double mid = 0.5 * (lo + hi);
            if (this.inside(x0 + mid * (x1 - x0), y, z0 + mid * (z1 - z0))) {
               lo = mid;
            } else {
               hi = mid;
            }
         }

         return 0.5 * (lo + hi);
      } else {
         return Double.NaN;
      }
   }

   default double overhead(double x, double z, double fromY, double up) {
      if (up <= 0.0) {
         return Double.NaN;
      } else {
         Vec3 hit = this.along(new Vec3(x, fromY, z), new Vec3(x, fromY + up, z));
         return hit == null ? Double.NaN : hit.y;
      }
   }
}

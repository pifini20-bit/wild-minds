package com.wildminds.liveengine.fauna.move;

import java.util.List;
import net.minecraft.world.phys.Vec3;

public final class Glide {
   private static final int SOLVE_STEPS = 16;

   private Glide() {
   }

   public static List<Vec3> approach(Vec3 at, Vec3 heading, Vec3 site) {
      Vec3 flare = flarePoint(at, heading, site);
      double high = at.y - flare.y;
      double flat = flat(at, flare);
      if (high <= flat * MoveTuning.GLIDE_SLOPE) {
         return List.of(at, flare);
      } else if (high <= flat * MoveTuning.DIVE_SLOPE) {
         double dive = (high - flat * MoveTuning.GLIDE_SLOPE) / (MoveTuning.DIVE_SLOPE - MoveTuning.GLIDE_SLOPE);
         Vec3 toward = new Vec3(flare.x - at.x(), 0.0, flare.z - at.z()).normalize();
         return List.of(at, at.add(toward.scale(dive)).subtract(0.0, dive * MoveTuning.DIVE_SLOPE, 0.0), flare);
      } else {
         Vec3 out = flatUnit(heading);
         double low = 0.0;
         double upper = high / MoveTuning.DIVE_SLOPE;

         for (int i = 0; i < 16; i++) {
            double run = (low + upper) * 0.5;
            Vec3 turn = turnPoint(at, out, run);
            double back = flat(turn, site);
            if (turn.y - site.y > 3.0 + (back - run(0.0)) * MoveTuning.GLIDE_SLOPE) {
               low = run;
            } else {
               upper = run;
            }
         }

         Vec3 turn = turnPoint(at, out, upper);
         return List.of(at, turn, flarePoint(turn, out, site));
      }
   }

   private static Vec3 turnPoint(Vec3 at, Vec3 out, double run) {
      return at.add(out.scale(run)).subtract(0.0, run * MoveTuning.DIVE_SLOPE, 0.0);
   }

   private static double run(double high) {
      return (3.0 + high) / MoveTuning.GLIDE_SLOPE;
   }

   private static Vec3 flarePoint(Vec3 from, Vec3 heading, Vec3 site) {
      Vec3 back = new Vec3(from.x - site.x, 0.0, from.z - site.z);
      if (back.lengthSqr() < 1.0) {
         back = flatUnit(heading).scale(-1.0);
      }

      return site.add(back.normalize().scale(run(0.0))).add(0.0, 3.0, 0.0);
   }

   private static Vec3 flatUnit(Vec3 heading) {
      Vec3 flat = new Vec3(heading.x, 0.0, heading.z);
      return flat.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
   }

   private static double flat(Vec3 a, Vec3 b) {
      return Math.hypot(a.x - b.x, a.z - b.z);
   }
}

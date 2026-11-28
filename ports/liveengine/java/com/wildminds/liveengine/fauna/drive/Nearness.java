package com.wildminds.liveengine.fauna.drive;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.know.Territory;

public final class Nearness {
   private Nearness() {
   }

   public static float discount(double distance, double span, float floor) {
      float near = Territory.homeAdvantage(distance, (float)span);
      return Mth.lerp(near, floor, 1.0F);
   }
}

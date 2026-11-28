package com.wildminds.liveengine.fauna.sense;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.api.Hurt;

public final class TouchSense {
   private TouchSense() {
   }

   public static float severity(Hurt hurt, float maxHealth) {
      if (maxHealth <= 0.0F) {
         return 1.0F;
      } else {
         float fraction = hurt.amount() / maxHealth;
         return Mth.clamp(fraction / 0.25F, 0.0F, 1.0F);
      }
   }
}

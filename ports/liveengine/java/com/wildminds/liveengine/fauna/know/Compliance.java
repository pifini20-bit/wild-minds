package com.wildminds.liveengine.fauna.know;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.drive.BidShape;

public final class Compliance {
   private Compliance() {
   }

   public static float ceiling(float bond, float steadiness, float sympathy, float estrangement) {
      float nature = ObedienceTuning.C_EQ_BASE.f()
         + ObedienceTuning.C_EQ_STEADINESS_WEIGHT.f() * steadiness
         + ObedienceTuning.C_EQ_SYMPATHY_WEIGHT.f() * sympathy;
      float earned = Mth.clamp(bond / 1000.0F, 0.0F, 1.0F);
      return (nature + (1.0F - nature) * earned) * (1.0F - Mth.clamp(estrangement / SocialBookTuning.PERMANENT_BAND.f(), 0.0F, 1.0F));
   }

   private static float wear(float weight, float need, float theta) {
      return 1.0F - weight * BidShape.feltUrgent(need, theta);
   }

   public static float temper(float hunger, float fatigue, float fear, float anger, float hungerLine, float fearLine, float angerLine) {
      return wear(ObedienceTuning.W_HUNGER.f(), hunger, hungerLine)
         * wear(ObedienceTuning.W_FATIGUE.f(), fatigue, ObedienceTuning.LATE_LINE.f())
         * wear(ObedienceTuning.W_FEAR.f(), fear, fearLine)
         * wear(ObedienceTuning.W_ANGER.f(), anger, angerLine);
   }

   public static float away(long ticksGone, int level) {
      return ticksGone <= 0L
         ? 1.0F
         : (float)Math.pow(0.5, ticksGone / (ObedienceTuning.ABSENCE_TICKS.f() * Math.pow(level, ObedienceTuning.ABSENCE_POWER.d())));
   }
}

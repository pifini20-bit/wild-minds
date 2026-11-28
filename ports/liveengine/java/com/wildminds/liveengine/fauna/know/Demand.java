package com.wildminds.liveengine.fauna.know;

import com.wildminds.liveengine.fauna.api.Order;

public final class Demand {
   private Demand() {
   }

   public static float of(Order order, float worstAlarm, float ownerDanger, float bravery) {
      return switch (order) {
         case STAY -> ObedienceTuning.D_STAY_BASE.f() + ObedienceTuning.D_STAY_THREAT.f() * worstAlarm;
         case FOLLOW -> ObedienceTuning.D_FOLLOW_BASE.f() + ObedienceTuning.D_FOLLOW_DANGER.f() * ownerDanger * (1.0F - bravery);
         case FREE -> 0.0F;
      };
   }

   public static boolean obeys(float compliance, float demand) {
      return compliance >= demand;
   }
}

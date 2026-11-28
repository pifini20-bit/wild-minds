package com.wildminds.liveengine.body.locomotion;

import com.wildminds.liveengine.body.physics.PhysicsSheet;
import com.wildminds.liveengine.chassis.FaunaBase;

public final class Plunge {
   private Plunge() {
   }

   public static boolean flies(FaunaBase body) {
      if (!body.isUnderWater()) {
         return true;
      } else {
         int budget = PhysicsSheet.loaded() ? PhysicsSheet.of(body).water().plungeTicks() : 30;
         boolean fast = body.skimsWater() || body.steeredByRider() && !body.level().isClientSide();
         return fast && body.getMaxAirSupply() - body.getAirSupply() < budget;
      }
   }
}

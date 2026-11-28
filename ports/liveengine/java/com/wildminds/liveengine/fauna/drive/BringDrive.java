package com.wildminds.liveengine.fauna.drive;

public final class BringDrive implements Drive {
   public static final String ID = "bring";

   @Override
   public String id() {
      return "bring";
   }

   @Override
   public float score(DriveContext context) {
      if (!context.unlocked("bring")) {
         return 0.0F;
      } else if (context.carriesGift()) {
         return 0.55F;
      } else {
         return context.giftInSight() != null ? 0.3F : 0.0F;
      }
   }
}

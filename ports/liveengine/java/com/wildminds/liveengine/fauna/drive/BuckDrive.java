package com.wildminds.liveengine.fauna.drive;

import java.util.UUID;
import com.wildminds.liveengine.fauna.know.Representation;

public final class BuckDrive implements Drive {
   public static final String ID = "buck";

   @Override
   public String id() {
      return "buck";
   }

   @Override
   public boolean occupies(DriveContext context) {
      return true;
   }

   @Override
   public String store() {
      return null;
   }

   @Override
   public boolean needsASubject() {
      return true;
   }

   @Override
   public float score(DriveContext context) {
      UUID rider = context.unwelcomeRider();
      return rider == null ? 0.0F : BidShape.feltUrgent(unease(context, rider), SurvivalTuning.THREAT_THETA_TIMID.f());
   }

   public static float unease(DriveContext context, UUID rider) {
      if (!context.owned()) {
         return 1.0F;
      } else {
         for (Representation rep : context.known()) {
            if (rep.id().equals(rider)) {
               return switch (rep.relation().type()) {
                  case PACK, IGNORES, PLAYS_WITH -> 0.0F;
                  case UNCOMFORTABLE -> Math.max(ThreatDrive.threatStore(context), Arousal.anger(context));
                  default -> 1.0F;
               };
            }
         }

         return 1.0F;
      }
   }
}

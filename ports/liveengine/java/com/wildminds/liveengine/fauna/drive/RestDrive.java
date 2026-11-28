package com.wildminds.liveengine.fauna.drive;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Bend;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.SocialBook;
import com.wildminds.liveengine.fauna.know.Wants;

public final class RestDrive implements Drive {
   public static final String ID = "rest";
   private static final RestDrive BID = new RestDrive();

   @Override
   public String id() {
      return "rest";
   }

   @Override
   public Wants.Want shows() {
      return Wants.Want.TIRED;
   }

   @Override
   public String store() {
      return "fatigue";
   }

   @Override
   public boolean satiates() {
      return false;
   }

   @Override
   public float score(DriveContext context) {
      float debt = context.reservoir("fatigue");
      if (debt <= 0.0F) {
         return 0.0F;
      } else if (context.carrying()) {
         return 0.0F;
      } else {
         float languor = 1.0F - context.trait(Trait.ENERGY);
         float active = BidShape.threshold(languor, 0.9F, 1.0F);
         float inactive = BidShape.threshold(languor, 0.2F, 0.35F);
         float theta = context.asleep() ? 0.0F : Mth.lerp(context.sleepPhase(), active, inactive);
         return BidShape.felt(debt, theta) * safety(context);
      }
   }

   public static float drowsiness(DriveContext context) {
      return context.speciesWeight("rest") * BID.score(context);
   }

   public static boolean overcome(DriveContext context) {
      return drowsiness(context) >= 0.85F;
   }

   private static float safety(DriveContext context) {
      float unease = ThreatDrive.threatStore(context) + Arousal.anger(context);

      for (Representation rep : context.known()) {
         unease += rep.alarm() * rep.angerShare();
         if (rep.tooClose() && Bend.uneasy(rep.relation().type())) {
            SocialBook.Opinion row = context.opinion(rep.id());
            unease += 1.0F - Bend.goodwill(row.like(), row.familiarity(), rep.relation());
         }
      }

      return Mth.clamp(1.0F - unease, 0.0F, 1.0F);
   }
}

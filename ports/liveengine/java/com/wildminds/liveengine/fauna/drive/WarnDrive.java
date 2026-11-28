package com.wildminds.liveengine.fauna.drive;

import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.know.Manner;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;
import com.wildminds.liveengine.fauna.know.Wants;

public final class WarnDrive implements Drive {
   public static final String ID = "warn";

   @Override
   public String id() {
      return "warn";
   }

   @Override
   public Wants.Want shows() {
      return Wants.Want.THREATENED;
   }

   @Override
   public Representation warns(DriveContext context) {
      return subject(context);
   }

   @Override
   public boolean occupies(DriveContext context) {
      return true;
   }

   @Override
   public boolean needsASubject() {
      return true;
   }

   @Override
   public float score(DriveContext context) {
      Representation about = subject(context);
      if (about == null) {
         return 0.0F;
      } else {
         float lead = Math.min(Math.max(fearShadow(context), Math.max(warShadow(context), rivalShadow(context))), 0.2F);
         if (lead <= 0.0F) {
            return 0.0F;
         } else {
            double gap = context.estimate(about).distanceTo(context.position());
            float near = Nearness.discount(gap, context.sightRange(), 0.25F);
            return lead * near * (1.0F - likeRelief(context, about));
         }
      }
   }

   public static float likeRelief(DriveContext context, Representation about) {
      float earned = Mth.clamp(context.opinion(about.id()).like() / SocialBookTuning.PERMANENT_BAND.f(), 0.0F, 1.0F);
      float calm = 1.0F - Manner.pressureFactor(about.manner());
      return 0.75F * earned * calm;
   }

   public static float fearShadow(DriveContext context) {
      float store = ThreatDrive.threatStore(context);
      return store <= 0.0F ? 0.0F : BidShape.feltUrgent(store, 0.6F * ThreatDrive.theta(context));
   }

   public static float warShadow(DriveContext context) {
      Representation worst = EnmityDrive.worstBristling(context);
      if (worst == null) {
         return 0.0F;
      } else {
         float menace = EnmityDrive.bristle(context, worst, 0.0F);
         return menace <= 0.0F ? 0.0F : BidShape.felt(menace, 0.6F * EnmityDrive.theta(context));
      }
   }

   public static float rivalShadow(DriveContext context) {
      float press = Presses.sum(context, RivalDrive::press);
      return press <= 0.0F ? 0.0F : BidShape.felt(press, 0.6F * RivalDrive.threshold(context));
   }

   @Nullable
   public static Representation subject(DriveContext context) {
      float fear = fearShadow(context);
      float war = warShadow(context);
      float rival = rivalShadow(context);
      if (fear <= 0.0F && war <= 0.0F && rival <= 0.0F) {
         return null;
      } else if (rival >= war && rival >= fear) {
         return RivalDrive.worstRival(context);
      } else {
         return war >= fear ? EnmityDrive.worstBristling(context) : worstFright(context);
      }
   }

   @Nullable
   private static Representation worstFright(DriveContext context) {
      Representation best = null;
      float worst = 0.0F;

      for (Representation rep : context.known()) {
         float fright = ThreatDrive.fright(rep);
         if (fright > worst) {
            worst = fright;
            best = rep;
         }
      }

      return best;
   }

   public static float actBid(DriveContext context) {
      return Math.max(new ThreatDrive().score(context), new EnmityDrive().score(context));
   }

   public static String leadingSide(DriveContext context) {
      float fear = fearShadow(context);
      float war = warShadow(context);
      if (fear <= 0.0F && war <= 0.0F) {
         return "nothing";
      } else {
         return war >= fear ? "war" : "fear";
      }
   }
}

package com.wildminds.liveengine.fauna.drive;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Bend;
import com.wildminds.liveengine.fauna.know.Courage;
import com.wildminds.liveengine.fauna.know.Herd;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.Wants;

public final class ThreatDrive implements Drive {
   public static final String ID = "threat";

   @Override
   public String id() {
      return "threat";
   }

   @Override
   public Wants.Want shows() {
      return Wants.Want.THREATENED;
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
      return fear(context);
   }

   public static float fear(DriveContext context) {
      float store = threatStore(context);
      return store <= 0.0F ? 0.0F : BidShape.feltUrgent(store, theta(context));
   }

   @Override
   public float settles(DriveContext context) {
      float own = context.trait(Trait.BRAVERY);
      return Courage.calm(own >= 1.0F ? 0.0F : (context.courage() - own) / (1.0F - own));
   }

   public static float theta(DriveContext context) {
      float timidity = 1.0F - context.courage();
      return BidShape.threshold(timidity, SurvivalTuning.THREAT_THETA_TIMID.f(), SurvivalTuning.THREAT_THETA_BOLD.f())
         * Bend.condition(context.healthFraction());
   }

   public static float threatStore(DriveContext context) {
      float sum = 0.0F;

      for (Representation rep : context.known()) {
         sum += felt(context, rep);
      }

      if (panicRun(context) != null) {
         sum += context.contagion();
      }

      sum += context.cageFear();
      return Mth.clamp(sum, 0.0F, 1.0F);
   }

   public static float fright(Representation rep) {
      return rep.alarm() * rep.fearShare();
   }

   public static float felt(DriveContext context, Representation rep) {
      float fright = fright(rep);
      if (fright <= 0.0F) {
         return 0.0F;
      } else {
         double safe = 24.0 * (1.0 + rep.fear() * 0.5);
         double gap = context.estimate(rep).distanceTo(context.position());
         return fright * (float)Mth.clamp((safe * 1.5 - gap) / (safe * 0.5), 0.0, 1.0);
      }
   }

   @Nullable
   public static UUID leadThreat(DriveContext context) {
      UUID lead = null;
      float most = 0.0F;

      for (Representation rep : context.known()) {
         float fright = felt(context, rep);
         if (fright > most && rep.id() != null) {
            most = fright;
            lead = rep.id();
         }
      }

      return lead;
   }

   public static List<Vec3> threatPoints(DriveContext context) {
      List<Vec3> out = new ArrayList<>();

      for (Representation rep : context.known()) {
         if (felt(context, rep) > 0.0F) {
            out.add(context.estimate(rep));
         }
      }

      Vec3 run = panicRun(context);
      if (run != null) {
         out.add(context.position().subtract(run.normalize().scale(24.0)));
      }

      Vec3 cage = context.cage();
      if (cage != null && context.cageFear() > 0.0F) {
         out.add(cage);
      }

      return out;
   }

   @Nullable
   private static Vec3 panicRun(DriveContext context) {
      return context.contagion() < 0.34F ? null : Herd.fleeing(context.known(), context.age(), 30, 0.05);
   }
}

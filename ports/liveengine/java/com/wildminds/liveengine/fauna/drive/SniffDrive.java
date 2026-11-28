package com.wildminds.liveengine.fauna.drive;

import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.api.RelationType;
import com.wildminds.liveengine.fauna.identity.Temper;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.CourtshipTuning;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.SocialBook;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;

public final class SniffDrive implements Drive {
   public static final String ID = "sniff";

   @Override
   public String id() {
      return "sniff";
   }

   @Override
   public boolean needsASubject() {
      return true;
   }

   @Override
   public boolean occupies(DriveContext context) {
      return true;
   }

   @Override
   public float score(DriveContext context) {
      Representation stranger = subject(context);
      if (stranger == null) {
         return 0.0F;
      } else {
         double gap = context.estimate(stranger).distanceTo(context.position());
         float near = Nearness.discount(gap, context.sightRange(), 0.25F);
         return 0.35F * curiosity(context, stranger) * near * (1.0F - Arousal.arousal(context));
      }
   }

   public static float curiosity(DriveContext context, Representation rep) {
      SocialBook.Opinion row = context.opinion(rep.id());
      float unknown = Mth.clamp(1.0F - row.familiarity() / SocialBookTuning.KEEP_FAMILIAR.f(), 0.0F, 1.0F);
      float stirred = Mth.clamp(Math.max(row.fear(), row.anger()), 0.0F, 1.0F);
      return Mth.clamp(context.trait(Trait.BRAVERY), 0.0F, 1.0F) * unknown * (1.0F - stirred);
   }

   public static boolean prowls(Temper temper) {
      return temper.get(Trait.AGGRESSION) > temper.get(Trait.NERVOUSNESS);
   }

   @Nullable
   public static Representation subject(DriveContext context) {
      Representation best = null;
      double nearest = Double.MAX_VALUE;

      for (Representation rep : context.known()) {
         if (rep.visible()
            && rep.answers()
            && !(rep.manner() > CourtshipTuning.CALM_MANNER.f())
            && rep.staticRelation().type() != RelationType.EATS
            && (rep.staticRelation().type() != RelationType.RIVAL || Knowledge.household(context.owned(), rep))
            && !(curiosity(context, rep) <= 0.0F)) {
            double gap = context.estimate(rep).distanceTo(context.position());
            if (gap < nearest) {
               nearest = gap;
               best = rep;
            }
         }
      }

      return best;
   }
}

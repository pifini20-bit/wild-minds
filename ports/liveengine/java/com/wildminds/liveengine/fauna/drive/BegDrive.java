package com.wildminds.liveengine.fauna.drive;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Courtship;
import com.wildminds.liveengine.fauna.know.Larder;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;
import com.wildminds.liveengine.fauna.know.Wants;

public final class BegDrive implements Drive {
   public static final String ID = "beg";

   @Override
   public String id() {
      return "beg";
   }

   @Override
   public Wants.Want shows() {
      return Wants.Want.HUNGRY;
   }

   @Override
   public boolean needsASubject() {
      return true;
   }

   @Override
   public float score(DriveContext context) {
      Larder.Offer best = bestOffer(context, null);
      if (best == null) {
         return 0.0F;
      } else {
         float bid = worth(context, best) * keenness(context, best) * band(context, best.holder());
         Representation holder = holderOf(context, best);
         boolean askedHand = holder != null && !best.edible() && asksFor(holder, best) && holder.asked().engages() == Check.Engagement.TOUCH;
         return askedHand ? Math.max(bid, 0.35F * (1.0F - Mth.clamp(holder.alarm(), 0.0F, 1.0F))) : bid;
      }
   }

   public static boolean asksFor(Representation holder, @Nullable Larder.Offer offer) {
      Check asked = holder.asked();
      if (asked == null || offer == null) {
         return false;
      } else {
         return offer.edible()
            ? Courtship.actOf(asked) == Courtship.Act.MEAL
            : asked.engages() == Check.Engagement.TOUCH || asked.engages() == Check.Engagement.RODEO;
      }
   }

   @Nullable
   private static Representation holderOf(DriveContext context, Larder.Offer offer) {
      for (Representation rep : context.known()) {
         if (rep.id().equals(offer.holder())) {
            return rep;
         }
      }

      return null;
   }

   public static boolean asksToEat(DriveContext context, @Nullable UUID courter) {
      if (courter == null) {
         return false;
      } else {
         for (Representation rep : context.known()) {
            if (rep.id().equals(courter)) {
               return rep.asked() != null && Courtship.actOf(rep.asked()) == Courtship.Act.MEAL;
            }
         }

         return false;
      }
   }

   public static float keenness(DriveContext context, Larder.Offer offer) {
      return offer.edible() && !asksToEat(context, offer.holder())
         ? ForageDrive.keenness(context)
         : Mth.lerp(Mth.clamp(context.trait(Trait.SYMPATHY), 0.0F, 1.0F), 0.35F, 1.0F);
   }

   public static float band(DriveContext context, UUID holder) {
      float like = Mth.clamp(context.opinion(holder).like() / SocialBookTuning.PERMANENT_BAND.f(), 0.0F, 1.0F);
      return Mth.lerp(like, 0.15F, 0.35F);
   }

   @Nullable
   public static Larder.Offer bestOffer(DriveContext context, @Nullable UUID incumbent) {
      List<Larder.Offer> candidates = context.offers();
      Larder.Offer current = null;
      if (incumbent != null) {
         for (Larder.Offer offer : candidates) {
            if (offer.holder().equals(incumbent)) {
               current = offer;
               break;
            }
         }
      }

      return Election.elect(current, candidates, offerx -> worth(context, offerx), 2.0F);
   }

   public static float worth(DriveContext context, Larder.Offer offer) {
      Representation holder = null;

      for (Representation rep : context.known()) {
         if (rep.id().equals(offer.holder())) {
            holder = rep;
            break;
         }
      }

      if (holder == null) {
         return 0.0F;
      } else {
         double gap = context.estimate(holder).distanceTo(context.position());
         float near = Nearness.discount(gap, context.sightRange(), 0.25F);
         return Mth.clamp(offer.craving(), 0.0F, 1.0F) * (1.0F - Mth.clamp(holder.alarm(), 0.0F, 1.0F)) * near;
      }
   }
}

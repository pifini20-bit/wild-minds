package com.wildminds.liveengine.fauna.drive;

import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.behavior.Duel;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Representation;

public final class RivalDrive implements Drive {
   public static final String ID = "rival";

   @Override
   public String id() {
      return "rival";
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
   public float score(DriveContext context) {
      float store = pressure(context);
      return store <= 0.0F ? 0.0F : BidShape.felt(store, threshold(context));
   }

   public static float pressure(DriveContext context) {
      return Presses.sum(context, RivalDrive::held);
   }

   @Override
   public boolean needsASubject() {
      return true;
   }

   public static float press(DriveContext context, Representation rep) {
      if (!rep.ritual() || rep.anger() <= 0.0F) {
         return 0.0F;
      } else if (rep.fleeing() && !context.disputeOpenWith(rep.id())) {
         return 0.0F;
      } else {
         float loudness = rep.alarm() * rep.angerShare() * Mth.clamp(rep.presence(), 0.0F, 1.0F);
         if (loudness <= 0.0F) {
            return 0.0F;
         } else if (context.settledWith(rep.id())) {
            return 0.0F;
         } else if (!context.disputeOpenWith(rep.id()) && Duel.yields(context.healthFraction(), context.trait(Trait.BRAVERY), 0.0F)) {
            return 0.0F;
         } else {
            float depth = Nearness.discount(
               context.estimate(rep).distanceTo(context.position()), SocialTuning.territoryRadius(context.territoryBase(), context.trait(Trait.DOMINANCE)), 0.25F
            );
            float patience = rep.unreachableAt(context.age(), 200) ? 0.25F : 1.0F;
            return Mth.clamp(loudness * patience * depth, 0.0F, 1.0F);
         }
      }
   }

   public static float held(DriveContext context, Representation rep) {
      float live = press(context, rep);
      if (!context.disputeOpenWith(rep.id())) {
         return live * (1.0F - context.calm(rep.id()));
      } else if (!context.settledWith(rep.id()) && rep.visible()) {
         return rep.unreachableAt(context.age(), 200) ? live : Math.max(live, threshold(context));
      } else {
         return live;
      }
   }

   public static float threshold(DriveContext context) {
      return SocialTuning.RIVAL_THETA.at(context.trait(Trait.AGGRESSION));
   }

   public static float gradientOf(DriveContext context, Representation rep) {
      float radius = SocialTuning.territoryRadius(context.territoryBase(), context.trait(Trait.DOMINANCE));
      double distance = context.estimate(rep).distanceTo(context.position());
      return SocialTuning.gradient(distance, radius);
   }

   @Nullable
   public static Representation worstRival(DriveContext context) {
      return Presses.worst(context, RivalDrive::held);
   }
}

package com.wildminds.liveengine.fauna.drive;

import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Courtship;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;
import com.wildminds.liveengine.fauna.know.Wants;

public final class FriendDrive implements Drive {
   public static final String ID = "friend";

   @Override
   public String id() {
      return "friend";
   }

   @Override
   public Wants.Want shows() {
      return Wants.Want.LONELY;
   }

   @Override
   public String store() {
      return "company";
   }

   @Override
   public float score(DriveContext context) {
      Representation friend = bestFriend(context);
      if (friend == null) {
         return 0.0F;
      } else {
         float like = context.opinion(friend.id()).like() * context.tie(friend);
         float apart = context.reservoir("company");
         float gap = BidShape.beyond(context.estimate(friend).distanceTo(context.position()), context.flockRadius(), context.sightRange());
         float theta = SocialTuning.PACK_THETA.at(context.trait(Trait.SYMPATHY));
         float bid = Mth.clamp(like, 0.0F, 1.0F) * BidShape.felt(apart, theta) * BidShape.gate(gap, apart);
         return wantsCompany(friend) ? Math.max(bid, 0.35F * (1.0F - context.trait(Trait.DOMINANCE))) : bid;
      }
   }

   private static boolean wantsCompany(Representation rep) {
      return rep.visible() && rep.asked() != null && Courtship.actOf(rep.asked()) == Courtship.Act.WALK;
   }

   @Nullable
   public static Representation bestFriend(DriveContext context) {
      Representation best = null;
      float bestLike = SocialBookTuning.PERMANENT_BAND.f();

      for (Representation rep : context.known()) {
         if (wantsCompany(rep)) {
            return rep;
         }

         float like = context.opinion(rep.id()).like();
         if (!(like <= bestLike) && !(context.tie(rep) <= 0.0F) && like > bestLike) {
            bestLike = like;
            best = rep;
         }
      }

      return best;
   }
}

package com.wildminds.liveengine.roost;

import javax.annotation.Nullable;

public final class RoostClaimRule {
   private RoostClaimRule() {
   }

   @Nullable
   public static String refusal(RoostClaimRule.Facts f) {
      if (f.alreadyHolds()) {
         return "already holds it";
      } else if (f.freeSlots() <= 0) {
         return "full";
      } else if (f.conqueror()) {
         return null;
      } else if (f.tame() && !f.placedByOwner()) {
         return "a tame creature claims only a roost its owner built";
      } else {
         return !f.packWithAll() ? "held by a creature outside its pack" : null;
      }
   }

   public record Facts(boolean alreadyHolds, int freeSlots, boolean tame, boolean placedByOwner, boolean packWithAll, boolean conqueror) {
   }
}

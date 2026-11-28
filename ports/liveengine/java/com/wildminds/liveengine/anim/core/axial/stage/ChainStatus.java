package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.Locale;

public record ChainStatus(
   double muscle, double flow, double airspeedShare, int contacts, int stuck, boolean anchored, double baseDeviation, double baseCap, double worstBend
) {
   public String line() {
      return String.format(
         Locale.ROOT,
         "muscle %.2f flow %.2f @ %.0f%% | contacts %d stuck %d | base %.1f deg of cap %.0f | worst bend %.1f deg | %s",
         this.muscle,
         this.flow,
         this.airspeedShare * 100.0,
         this.contacts,
         this.stuck,
         this.baseDeviation,
         this.baseCap,
         this.worstBend,
         this.anchored ? "anchored" : "free"
      );
   }
}

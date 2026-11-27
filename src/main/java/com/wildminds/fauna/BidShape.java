package com.wildminds.fauna;

import net.minecraft.util.Mth;

/**
 * How a need becomes a bid (Dragons Library's fauna.drive.BidShape): a sigmoid of the need against a threshold, so a need
 * well under its threshold bids next to nothing and one over it bids near its ceiling (0.7 for ordinary wants, 1 for an
 * emergency). A creature's temper moves the threshold: the keen bid early, the reluctant late.
 */
public final class BidShape {
   private BidShape() {
   }

   public static float felt(float need, float threshold) {
      return curve(need, threshold, 4.0F, 0.7F);
   }

   public static float feltUrgent(float need, float threshold) {
      return curve(need, threshold, 4.0F, 1.0F);
   }

   public static float feltUnder(float need, float threshold, float ceiling) {
      return curve(need, threshold, 4.0F, ceiling);
   }

   private static float curve(float need, float threshold, float sharpness, float ceiling) {
      float x = Mth.clamp(need, 0.0F, 1.0F);
      if (x <= 0.0F) {
         return 0.0F;
      }

      double xn = Math.pow(x, sharpness);
      double tn = Math.pow(Math.max(1.0E-4F, threshold), sharpness);
      return (float)(ceiling * xn / (xn + tn));
   }

   /** A cue (how far off the herd is, say), or desperation when the need is great, whichever is more. */
   public static float gate(float cue, float need) {
      float desperation = (float)Math.pow(Mth.clamp(need, 0.0F, 1.0F), 2.0);
      return Mth.clamp(Math.max(Mth.clamp(cue, 0.0F, 1.0F), desperation), 0.0F, 1.0F);
   }

   /** A threshold from a trait: {@code atKeen} for a trait of 1, {@code atReluctant} for 0. */
   public static float threshold(float trait, float atKeen, float atReluctant) {
      return Mth.lerp(Mth.clamp(trait, 0.0F, 1.0F), atReluctant, atKeen);
   }

   /** How far past a quiet zone a gap is, up to a range: 0 within the zone, 1 at the range. */
   public static float beyond(double gap, double quiet, double range) {
      double horizon = Math.max(1.0, range);
      double zone = Mth.clamp(quiet, 0.0, horizon);
      return (float)Mth.clamp((gap - zone) / Math.max(1.0, horizon - zone), 0.0, 1.0);
   }

   /** Health's weight on fear and on anger: a hurt creature frightens sooner and fights later. */
   public static float condition(float health) {
      return 0.4F + 0.6F * Mth.clamp(health, 0.0F, 1.0F);
   }
}

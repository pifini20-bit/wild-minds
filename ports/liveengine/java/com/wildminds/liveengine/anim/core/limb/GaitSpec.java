package com.wildminds.liveengine.anim.core.limb;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.function.ToDoubleFunction;

public record GaitSpec(
   double reverseFrom,
   double zone,
   double strideShare,
   double strideFloor,
   int strideTicks,
   int stepTicks,
   double stepSpeed,
   double liftShare,
   int leadTicks,
   double leashShare,
   double leadShare,
   double paceShare,
   int triggerTicks,
   int releaseTicks,
   double landingRate,
   int turnTicks,
   int swingMinTicks,
   double liftFullShare,
   double landSpeed,
   double impact,
   int impactTicks,
   double clipLift
) {
   public static final GaitSpec DEFAULT = new GaitSpec(60.0, 0.6, 0.85, 0.4, 16, 8, 0.075, 0.25, 4, 2.0, 1.0, 4.0, 6, 6, 0.5, 6, -1, 0.0, 0.0, 1.0, 4, 0.15);

   public static GaitSpec parse(JsonObject json) {
      return parse(json, DEFAULT);
   }

   public static GaitSpec parse(JsonObject json, GaitSpec d) {
      return json == null
         ? d
         : new GaitSpec(
            num(json, "reverse_from", d.reverseFrom),
            num(json, "zone", d.zone),
            num(json, "stride_share", d.strideShare),
            num(json, "stride_floor", d.strideFloor),
            (int)num(json, "stride_ticks", d.strideTicks),
            (int)num(json, "step_ticks", d.stepTicks),
            num(json, "step_speed", d.stepSpeed),
            num(json, "lift_share", d.liftShare),
            (int)num(json, "lead_ticks", d.leadTicks),
            num(json, "leash_share", d.leashShare),
            num(json, "lead_share", d.leadShare),
            num(json, "pace_share", d.paceShare),
            (int)num(json, "trigger_ticks", d.triggerTicks),
            (int)num(json, "release_ticks", d.releaseTicks),
            num(json, "landing_rate", d.landingRate),
            (int)num(json, "turn_ticks", d.turnTicks),
            (int)num(json, "swing_min_ticks", d.swingMinTicks),
            num(json, "lift_full_share", d.liftFullShare),
            num(json, "land_speed", d.landSpeed),
            num(json, "impact", d.impact),
            (int)num(json, "impact_ticks", d.impactTicks),
            num(json, "clip_lift", d.clipLift)
         );
   }

   public int standingSwingMin() {
      return this.swingMinTicks >= 0 ? this.swingMinTicks : 2;
   }

   public int stridingSwingMin() {
      return Math.max(this.swingMinTicks, 0);
   }

   public double lift(double arc, double length, double leg) {
      return !(this.liftFullShare <= 0.0) && !(leg <= 0.0) ? arc * Math.min(1.0, length / (this.liftFullShare * leg)) : arc;
   }

   public static GaitSpec blend(List<GaitSpec> gaits, List<Double> weights) {
      double total = 0.0;
      int heavy = 0;

      for (int i = 0; i < weights.size(); i++) {
         total += weights.get(i);
         if (weights.get(i) > weights.get(heavy)) {
            heavy = i;
         }
      }

      if (gaits.size() != 1 && !(total <= 0.0)) {
         double[] w = new double[gaits.size()];

         for (int ix = 0; ix < w.length; ix++) {
            w[ix] = weights.get(ix) / total;
         }

         return new GaitSpec(
            mix(gaits, w, GaitSpec::reverseFrom),
            mix(gaits, w, GaitSpec::zone),
            mix(gaits, w, GaitSpec::strideShare),
            mix(gaits, w, GaitSpec::strideFloor),
            (int)Math.round(mix(gaits, w, GaitSpec::strideTicks)),
            (int)Math.round(mix(gaits, w, GaitSpec::stepTicks)),
            mix(gaits, w, GaitSpec::stepSpeed),
            mix(gaits, w, GaitSpec::liftShare),
            (int)Math.round(mix(gaits, w, GaitSpec::leadTicks)),
            mix(gaits, w, GaitSpec::leashShare),
            mix(gaits, w, GaitSpec::leadShare),
            mix(gaits, w, GaitSpec::paceShare),
            (int)Math.round(mix(gaits, w, GaitSpec::triggerTicks)),
            (int)Math.round(mix(gaits, w, GaitSpec::releaseTicks)),
            mix(gaits, w, GaitSpec::landingRate),
            (int)Math.round(mix(gaits, w, GaitSpec::turnTicks)),
            (int)Math.round(mix(gaits, w, GaitSpec::swingMinTicks)),
            mix(gaits, w, GaitSpec::liftFullShare),
            mix(gaits, w, GaitSpec::landSpeed),
            mix(gaits, w, GaitSpec::impact),
            (int)Math.round(mix(gaits, w, GaitSpec::impactTicks)),
            mix(gaits, w, GaitSpec::clipLift)
         );
      } else {
         return gaits.get(heavy);
      }
   }

   private static double mix(List<GaitSpec> gaits, double[] w, ToDoubleFunction<GaitSpec> f) {
      double sum = 0.0;

      for (int i = 0; i < w.length; i++) {
         sum += w[i] * f.applyAsDouble(gaits.get(i));
      }

      return sum;
   }

   private static double num(JsonObject json, String key, double fallback) {
      return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsDouble() : fallback;
   }
}

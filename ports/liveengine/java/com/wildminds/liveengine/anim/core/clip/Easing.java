package com.wildminds.liveengine.anim.core.clip;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;

public final class Easing {
   private static final Map<String, Easing> NAMED = new LinkedHashMap<>();
   private final String name;
   private final DoubleFunction<DoubleUnaryOperator> curve;
   private final DoubleUnaryOperator plain;
   private final boolean keyframeData;
   private static final DoubleUnaryOperator CATMULL_ROM = inOut(n -> catmullRom(n, 0.0, 0.0, 1.0, 1.0));
   public static final Easing LINEAR = register("linear", arg -> t -> t);
   public static final Easing CATMULLROM = new Easing("catmullrom", arg -> CATMULL_ROM, true);
   private static final double[] NO_ARGS = new double[0];

   private Easing(String name, DoubleFunction<DoubleUnaryOperator> curve, boolean keyframeData) {
      this.name = name;
      this.curve = curve;
      this.plain = curve.apply(Double.NaN);
      this.keyframeData = keyframeData;
   }

   private static Easing register(String name, DoubleFunction<DoubleUnaryOperator> curve) {
      Easing easing = new Easing(name, curve, false);
      NAMED.put(name, easing);
      return easing;
   }

   private static void family(String name, DoubleFunction<DoubleUnaryOperator> in) {
      register("easein" + name, arg -> in.apply(arg));
      register("easeout" + name, arg -> out(in.apply(arg)));
      register("easeinout" + name, arg -> inOut(in.apply(arg)));
   }

   private static DoubleUnaryOperator out(DoubleUnaryOperator f) {
      return t -> 1.0 - f.applyAsDouble(1.0 - t);
   }

   private static DoubleUnaryOperator inOut(DoubleUnaryOperator f) {
      return t -> t < 0.5 ? f.applyAsDouble(t * 2.0) / 2.0 : 1.0 - f.applyAsDouble((1.0 - t) * 2.0) / 2.0;
   }

   private static double catmullRom(double delta, double p0, double p1, double p2, double p3) {
      return 0.5
         * (2.0 * p1 + (p2 - p0) * delta + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * delta * delta + (3.0 * p1 - p0 - 3.0 * p2 + p3) * delta * delta * delta);
   }

   public static Easing named(String name) {
      return name == null ? null : NAMED.get(name.toLowerCase(Locale.ROOT));
   }

   public static List<String> names() {
      return List.copyOf(NAMED.keySet());
   }

   public static Easing namedOrLinear(String name) {
      Easing easing = named(name);
      return easing == null ? LINEAR : easing;
   }

   public String name() {
      return this.name;
   }

   public boolean keyframeData() {
      return this.keyframeData;
   }

   public DoubleUnaryOperator curve(double argument) {
      return Double.isNaN(argument) ? this.plain : this.curve.apply(argument);
   }

   public static double lerp(Keyframe keyframe, double tick, double length, double start, double end, Easing override) {
      Easing authored = keyframe == null ? LINEAR : keyframe.easing();
      Easing easing = override;
      if (override == null || override.keyframeData && override != authored) {
         easing = authored;
      }

      if (tick >= length) {
         return easing == CATMULLROM ? end : (float)end;
      } else {
         double t = tick / length;
         if (easing == LINEAR) {
            return start + (end - start) * t;
         } else {
            double[] args = keyframe == null ? NO_ARGS : keyframe.args();
            if (easing == CATMULLROM) {
               return args.length < 2 ? start + (end - start) * CATMULL_ROM.applyAsDouble(t) : catmullRom(t, args[0], start, end, args[1]);
            } else {
               return start + (end - start) * easing.curve(args.length == 0 ? Double.NaN : args[0]).applyAsDouble(t);
            }
         }
      }
   }

   @Override
   public String toString() {
      return this.name;
   }

   static {
      NAMED.put("none", LINEAR);
      register("step", arg -> {
         double n = Double.isNaN(arg) ? 2.0 : arg;
         if (n < 2.0) {
            throw new IllegalArgumentException("Steps must be >= 2, got: " + n);
         } else {
            int steps = (int)n;
            return t -> {
               if (t < 0.0) {
                  return 0.0;
               } else {
                  double stepLength = 1.0 / steps;
                  double last = (steps - 1) * stepLength;
                  if (t > last) {
                     return last;
                  } else {
                     int left = 0;
                     int right = steps - 1;

                     while (right - left != 1) {
                        int test = left + (right - left) / 2;
                        if (t >= test * stepLength) {
                           left = test;
                        } else {
                           right = test;
                        }
                     }

                     return left * stepLength;
                  }
               }
            };
         }
      });
      family("sine", arg -> n -> 1.0 - Math.cos(n * Math.PI / 2.0));
      family("quad", arg -> n -> n * n);
      family("cubic", arg -> n -> n * n * n);
      family("quart", arg -> n -> Math.pow(n, 4.0));
      family("quint", arg -> n -> Math.pow(n, 5.0));
      family("expo", arg -> n -> Math.pow(2.0, 10.0 * (n - 1.0)));
      family("circ", arg -> n -> 1.0 - Math.sqrt(1.0 - n * n));
      family("back", arg -> {
         double n2 = Double.isNaN(arg) ? 1.70158 : arg * 1.70158;
         return t -> t * t * ((n2 + 1.0) * t - n2);
      });
      family("elastic", arg -> {
         double n2 = Double.isNaN(arg) ? 1.0 : arg;
         return t -> 1.0 - Math.pow(Math.cos(t * Math.PI / 2.0), 3.0) * Math.cos(t * n2 * Math.PI);
      });
      family(
         "bounce",
         arg -> {
            double n2 = Double.isNaN(arg) ? 0.5 : arg;
            return t -> Math.min(
               Math.min(7.5625 * t * t, 30.25 * n2 * Math.pow(t - 0.54545456F, 2.0) + 1.0 - n2),
               Math.min(
                  121.0 * n2 * n2 * Math.pow(t - 0.8181818F, 2.0) + 1.0 - n2 * n2, 484.0 * n2 * n2 * n2 * Math.pow(t - 0.95454544F, 2.0) + 1.0 - n2 * n2 * n2
               )
            );
         }
      );
      NAMED.put("catmullrom", CATMULLROM);
   }
}

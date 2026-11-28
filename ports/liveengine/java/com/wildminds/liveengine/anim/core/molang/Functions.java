package com.wildminds.liveengine.anim.core.molang;

import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

final class Functions {
   private static final Map<String, Functions.Function> TABLE = new HashMap<>();

   private Functions() {
   }

   private static void pure(String name, int arguments, Functions.Body body) {
      TABLE.put(name, new Functions.Function(arguments, true, body));
   }

   private static void random(String name, int arguments, Functions.Body body) {
      TABLE.put(name, new Functions.Function(arguments, false, body));
   }

   private static void curve(String name, DoubleUnaryOperator in) {
      DoubleUnaryOperator out = t -> 1.0 - in.applyAsDouble(1.0 - t);
      DoubleUnaryOperator inOut = t -> t < 0.5 ? in.applyAsDouble(t * 2.0) / 2.0 : 1.0 - in.applyAsDouble((1.0 - t) * 2.0) / 2.0;
      easing("ease_in_" + name, in);
      easing("ease_out_" + name, out);
      easing("ease_in_out_" + name, inOut);
   }

   private static void easing(String name, DoubleUnaryOperator curve) {
      pure(name, 3, a -> {
         double start = a[0].get();
         double end = a[1].get();
         double t = Math.max(0.0, Math.min(1.0, a[2].get()));
         return start + (end - start) * curve.applyAsDouble(t);
      });
   }

   private static double bounceOut(double t) {
      double n1 = 7.5625;
      double d1 = 2.75;
      if (t < 1.0 / d1) {
         return n1 * t * t;
      } else if (t < 2.0 / d1) {
         double var8;
         return n1 * (var8 = t - 1.5 / d1) * var8 + 0.75;
      } else {
         double var6;
         double var7;
         return t < 2.5 / d1 ? n1 * (var6 = t - 2.25 / d1) * var6 + 0.9375 : n1 * (var7 = t - 2.625 / d1) * var7 + 0.984375;
      }
   }

   private static double wrapDegrees(double degrees) {
      double d = degrees % 360.0;
      if (d >= 180.0) {
         d -= 360.0;
      }

      if (d < -180.0) {
         d += 360.0;
      }

      return d;
   }

   static void check(String name, int arguments) {
      function(name, arguments);
   }

   private static Functions.Function function(String name, int arguments) {
      String key = name.startsWith("math.") ? name.substring(5) : name;
      Functions.Function function = TABLE.get(key);
      if (function == null) {
         throw new IllegalArgumentException("no function " + name);
      } else if (arguments < function.arguments()) {
         throw new IllegalArgumentException(name + " takes " + function.arguments() + " arguments");
      } else {
         return function;
      }
   }

   static Molang.Value call(String name, Molang.Value[] args) {
      Functions.Function function = function(name, args.length);
      Functions.Body body = function.body();
      Molang.Value value = () -> body.apply(args);
      return function.pure() ? Molang.fold(value, args) : value;
   }

   static {
      pure("abs", 1, a -> Math.abs(a[0].get()));
      pure("acos", 1, a -> Math.acos(a[0].get()));
      pure("asin", 1, a -> Math.asin(a[0].get()));
      pure("atan", 1, a -> Math.atan(a[0].get()));
      pure("atan2", 2, a -> Math.atan2(a[0].get(), a[1].get()));
      pure("ceil", 1, a -> Math.ceil(a[0].get()));
      pure("floor", 1, a -> Math.floor(a[0].get()));
      pure("round", 1, a -> Math.round(a[0].get()));
      pure("trunc", 1, a -> {
         double v = a[0].get();
         return v < 0.0 ? Math.ceil(v) : Math.floor(v);
      });
      pure("clamp", 3, a -> {
         double v = a[0].get();
         double lo = a[1].get();
         double hi = a[2].get();
         return v < lo ? lo : (v > hi ? hi : v);
      });
      pure("max", 2, a -> Math.max(a[0].get(), a[1].get()));
      pure("min", 2, a -> Math.min(a[0].get(), a[1].get()));
      pure("cos", 1, a -> Math.cos(a[0].get() / 180.0 * Math.PI));
      pure("sin", 1, a -> Math.sin(a[0].get() / 180.0 * Math.PI));
      pure("exp", 1, a -> Math.exp(a[0].get()));
      pure("ln", 1, a -> Math.log(a[0].get()));
      pure("sqrt", 1, a -> Math.sqrt(a[0].get()));
      pure("mod", 2, a -> a[0].get() % a[1].get());
      pure("pow", 2, a -> Math.pow(a[0].get(), a[1].get()));
      pure("lerp", 3, a -> {
         double from = a[0].get();
         return from + (a[1].get() - from) * a[2].get();
      });
      pure("lerprotate", 3, a -> {
         double from = wrapDegrees(a[0].get());
         double to = wrapDegrees(a[1].get());
         double diff = from - to;
         if (diff > 180.0 || diff < -180.0) {
            to = from + Math.copySign(360.0 - Math.abs(diff), diff);
         }

         return from + (to - from) * a[2].get();
      });
      pure("hermite_blend", 1, a -> {
         double t = a[0].get();
         return t * t * (3.0 - 2.0 * t);
      });
      pure("copy_sign", 2, a -> {
         double magnitude = Math.abs(a[0].get());
         return a[1].get() < 0.0 ? -magnitude : magnitude;
      });
      pure("sign", 1, a -> {
         double v = a[0].get();
         return v < 0.0 ? -1.0 : (v > 0.0 ? 1.0 : 0.0);
      });
      pure("inverse_lerp", 3, a -> {
         double start = a[0].get();
         double end = a[1].get();
         return start == end ? 0.0 : (a[2].get() - start) / (end - start);
      });
      pure("min_angle", 1, a -> {
         double angle = a[0].get() % 360.0;
         if (angle >= 180.0) {
            angle -= 360.0;
         } else if (angle < -180.0) {
            angle += 360.0;
         }

         return angle;
      });
      random("random", 0, a -> {
         double r = Math.random();
         if (a.length >= 2) {
            double lo = Math.min(a[0].get(), a[1].get());
            double hi = Math.max(a[0].get(), a[1].get());
            return r * (hi - lo) + lo;
         } else {
            return a.length == 1 ? r * a[0].get() : r;
         }
      });
      random("random_integer", 2, a -> {
         double lo = Math.ceil(a[0].get());
         double hi = Math.floor(a[1].get());
         return Math.floor(Math.random() * (hi - lo) + lo);
      });
      random("die_roll", 3, a -> {
         double total = 0.0;

         for (int i = 0; i < a[0].get(); i++) {
            total += Math.random() * (a[2].get() - a[1].get()) + a[1].get();
         }

         return total;
      });
      random("die_roll_integer", 3, a -> {
         double total = 0.0;

         for (int i = 0; i < a[0].get(); i++) {
            total += Math.round(a[1].get() + Math.random() * (a[2].get() - a[1].get()));
         }

         return total;
      });
      curve("quad", t -> t * t);
      curve("cubic", t -> t * t * t);
      curve("quart", t -> t * t * t * t);
      curve("quint", t -> t * t * t * t * t);
      curve("sine", t -> 1.0 - Math.cos(t * Math.PI / 2.0));
      curve("expo", t -> t == 0.0 ? 0.0 : Math.pow(2.0, 10.0 * t - 10.0));
      curve("circ", t -> 1.0 - Math.sqrt(1.0 - t * t));
      curve("back", t -> 2.70158 * t * t * t - 1.70158 * t * t);
      curve("elastic", t -> t != 0.0 && t != 1.0 ? -Math.pow(2.0, 10.0 * t - 10.0) * Math.sin((t * 10.0 - 10.75) * (Math.PI * 2) / 3.0) : t);
      curve("bounce", t -> 1.0 - bounceOut(1.0 - t));
   }

   private interface Body {
      double apply(Molang.Value[] var1);
   }

   private record Function(int arguments, boolean pure, Functions.Body body) {
   }
}

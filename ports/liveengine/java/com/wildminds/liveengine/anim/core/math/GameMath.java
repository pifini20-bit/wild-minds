package com.wildminds.liveengine.anim.core.math;

public final class GameMath {
   public static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   public static final float RAD_TO_DEG = 180.0F / (float)Math.PI;

   private GameMath() {
   }

   public static int floor(double value) {
      int i = (int)value;
      return value < i ? i - 1 : i;
   }

   public static int floor(float value) {
      int i = (int)value;
      return value < i ? i - 1 : i;
   }

   public static int ceil(double value) {
      int i = (int)value;
      return value > i ? i + 1 : i;
   }

   public static int ceil(float value) {
      int i = (int)value;
      return value > i ? i + 1 : i;
   }

   public static double clamp(double value, double min, double max) {
      return value < min ? min : Math.min(value, max);
   }

   public static float clamp(float value, float min, float max) {
      return value < min ? min : Math.min(value, max);
   }

   public static float lerp(float delta, float start, float end) {
      return start + delta * (end - start);
   }

   public static double lerp(double delta, double start, double end) {
      return start + delta * (end - start);
   }

   public static float wrapDegrees(float value) {
      float f = value % 360.0F;
      if (f >= 180.0F) {
         f -= 360.0F;
      }

      if (f < -180.0F) {
         f += 360.0F;
      }

      return f;
   }

   public static double wrapDegrees(double value) {
      double d = value % 360.0;
      if (d >= 180.0) {
         d -= 360.0;
      }

      if (d < -180.0) {
         d += 360.0;
      }

      return d;
   }

   public static float rotLerp(float delta, float start, float end) {
      return start + delta * wrapDegrees(end - start);
   }

   public static Vec3 normalize(Vec3 v) {
      double d = Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
      return d < 1.0E-4 ? Vec3.ZERO : new Vec3(v.x / d, v.y / d, v.z / d);
   }
}

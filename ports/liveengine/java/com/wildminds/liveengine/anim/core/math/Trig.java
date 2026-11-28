package com.wildminds.liveengine.anim.core.math;

public final class Trig {
   private static final float[] SIN = new float[65536];
   public static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

   private Trig() {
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

   public static float sin(float value) {
      return SIN[(int)(value * 10430.378F) & 65535];
   }

   public static float cos(float value) {
      return SIN[(int)(value * 10430.378F + 16384.0F) & 65535];
   }

   static {
      for (int i = 0; i < SIN.length; i++) {
         SIN[i] = (float)Math.sin(i * Math.PI * 2.0 / 65536.0);
      }
   }
}

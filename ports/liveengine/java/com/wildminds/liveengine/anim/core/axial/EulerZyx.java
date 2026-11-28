package com.wildminds.liveengine.anim.core.axial;

import org.joml.Matrix3f;
import org.joml.Quaternionfc;

public final class EulerZyx {
   private EulerZyx() {
   }

   public static float[] near(Quaternionfc q, float nearX, float nearY, float nearZ, float[] out) {
      Matrix3f m = q.get(new Matrix3f());
      return near(m.m00, m.m10, m.m01, m.m11, m.m02, m.m12, m.m22, nearX, nearY, nearZ, out);
   }

   public static float[] near(
      double r00, double r01, double r10, double r11, double r20, double r21, double r22, double nearX, double nearY, double nearZ, float[] out
   ) {
      double beta = Math.asin(Math.max(-1.0, Math.min(1.0, -r20)));
      double ax;
      double ay;
      double az;
      double bx;
      double by;
      double bz;
      if (Math.cos(beta) > 1.0E-4) {
         ax = Math.atan2(r21, r22);
         az = Math.atan2(r10, r00);
         ay = beta;
         bx = ax + Math.PI;
         by = Math.PI - beta;
         bz = az + Math.PI;
      } else {
         double sum = Math.atan2(-r01, r11);
         ay = beta;
         ax = nearX;
         az = beta > 0.0 ? sum + nearX : sum - nearX;
         bx = nearX;
         by = beta;
         bz = az;
      }

      ax = unwrap(ax, nearX);
      ay = unwrap(ay, nearY);
      az = unwrap(az, nearZ);
      bx = unwrap(bx, nearX);
      by = unwrap(by, nearY);
      bz = unwrap(bz, nearZ);
      double da = sq(ax - nearX) + sq(ay - nearY) + sq(az - nearZ);
      double db = sq(bx - nearX) + sq(by - nearY) + sq(bz - nearZ);
      boolean a = da <= db;
      out[0] = (float)(a ? ax : bx);
      out[1] = (float)(a ? ay : by);
      out[2] = (float)(a ? az : bz);
      return out;
   }

   private static double unwrap(double angle, double near) {
      double twoPi = Math.PI * 2;
      return angle + twoPi * Math.rint((near - angle) / twoPi);
   }

   private static double sq(double v) {
      return v * v;
   }
}

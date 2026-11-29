package com.wildminds.liveengine.compat.client;

import org.joml.Matrix3f;
import org.joml.Matrix3fc;

/** A normal transformed by a normal matrix and normalised, one component at a time (1.20.1's normal(Matrix3f, x, y, z)). */
public final class Normals {
   private Normals() {
   }

   public static float x(Matrix3fc m, float x, float y, float z) {
      return component(m, x, y, z, 0);
   }

   public static float y(Matrix3fc m, float x, float y, float z) {
      return component(m, x, y, z, 1);
   }

   public static float z(Matrix3fc m, float x, float y, float z) {
      return component(m, x, y, z, 2);
   }

   private static float component(Matrix3fc m, float x, float y, float z, int i) {
      float tx = m.m00() * x + m.m10() * y + m.m20() * z;
      float ty = m.m01() * x + m.m11() * y + m.m21() * z;
      float tz = m.m02() * x + m.m12() * y + m.m22() * z;
      float len = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
      if (len == 0.0F) {
         return i == 1 ? 1.0F : 0.0F;
      }
      return (i == 0 ? tx : i == 1 ? ty : tz) / len;
   }
}

package com.wildminds.liveengine.anim.core.rig;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class RigCubes {
   private static final Vector3f SCRATCH = new Vector3f();

   private RigCubes() {
   }

   public static void bounds(RigCube cube, Vector3f min, Vector3f max) {
      Matrix4f local = turn(cube);
      float[] c = cube.corners();

      for (int i = 0; i + 2 < c.length; i += 3) {
         local.transformPosition(c[i], c[i + 1], c[i + 2], SCRATCH);
         min.min(SCRATCH);
         max.max(SCRATCH);
      }
   }

   public static Vector3f centre(RigCube cube, Vector3f dest) {
      dest.zero();
      float[] c = cube.corners();
      int n = c.length / 3;
      if (n == 0) {
         return dest;
      } else {
         Matrix4f local = turn(cube);
         Vector3f p = new Vector3f();

         for (int i = 0; i < n; i++) {
            dest.add(local.transformPosition(c[i * 3], c[i * 3 + 1], c[i * 3 + 2], p));
         }

         return dest.div(n);
      }
   }

   public static Vector3f farEnd(RigBone bone) {
      float x = 0.0F;
      float y = 0.0F;
      float z = 0.0F;
      float weight = 0.0F;
      Vector3f centre = new Vector3f();

      for (RigCube cube : bone.cubes()) {
         float volume = (float)Math.max(0.001, (double)cube.sizeX() * cube.sizeY() * cube.sizeZ());
         centre(cube, centre);
         x += centre.x * volume;
         y += centre.y * volume;
         z += centre.z * volume;
         weight += volume;
      }

      if (weight <= 0.0F) {
         return null;
      } else {
         float px = bone.pivotX() / 16.0F;
         float py = bone.pivotY() / 16.0F;
         float pz = bone.pivotZ() / 16.0F;
         Vector3f far = new Vector3f(2.0F * x / weight - px, 2.0F * y / weight - py, 2.0F * z / weight - pz);
         return far.distanceSquared(px, py, pz) < 1.0E-6F ? null : far;
      }
   }

   public static Matrix4f turn(RigCube cube) {
      float px = cube.pivotX() / 16.0F;
      float py = cube.pivotY() / 16.0F;
      float pz = cube.pivotZ() / 16.0F;
      Matrix4f local = new Matrix4f().translate(px, py, pz);
      if (cube.rotZ() != 0.0F) {
         local.rotateZ(cube.rotZ());
      }

      if (cube.rotY() != 0.0F) {
         local.rotateY(cube.rotY());
      }

      if (cube.rotX() != 0.0F) {
         local.rotateX(cube.rotX());
      }

      return local.translate(-px, -py, -pz);
   }
}

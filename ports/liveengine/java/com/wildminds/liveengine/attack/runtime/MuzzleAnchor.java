package com.wildminds.liveengine.attack.runtime;

import java.util.function.Supplier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class MuzzleAnchor {
   private MuzzleAnchor() {
   }

   public static boolean isExact(String boneName, String wanted) {
      return boneName.equalsIgnoreCase(wanted);
   }

   public static boolean matches(String boneName, String wanted) {
      return boneName.length() >= wanted.length() && boneName.regionMatches(true, 0, wanted, 0, wanted.length());
   }

   public static Vector3f rotatedOffset(Matrix4fc worldSpaceMatrix, Vector3f offset) {
      return worldSpaceMatrix.transformDirection(new Vector3f(offset));
   }

   @Nullable
   public static Vec3 resolve(Supplier<Vec3> mouth, Supplier<Vec3> head, Supplier<Vec3> eye) {
      Vec3 m = mouth.get();
      if (m != null) {
         return m;
      } else {
         Vec3 h = head.get();
         return h != null ? h : eye.get();
      }
   }

   public static String source(@Nullable Vec3 mouth, @Nullable Vec3 head) {
      if (mouth != null) {
         return "mouth";
      } else {
         return head != null ? "head" : "eye";
      }
   }
}

package com.wildminds.liveengine.ride.client;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class PoseView {
   private static final float NEAREST = 0.8F;
   private static final float FARTHEST = 16.0F;
   private static boolean active;
   private static float yaw;
   private static float pitch = 15.0F;
   private static float distance = 3.0F;

   private PoseView() {
   }

   public static void open(float bodyYaw) {
      active = true;
      yaw = bodyYaw + 90.0F;
      pitch = 15.0F;
      distance = 3.0F;
   }

   public static void close() {
      active = false;
   }

   public static boolean active() {
      return active;
   }

   public static void turn(double dYaw, double dPitch) {
      yaw = Mth.wrapDegrees(yaw + (float)dYaw);
      pitch = Mth.clamp(pitch + (float)dPitch, -89.0F, 89.0F);
   }

   public static void zoom(double factor) {
      distance = Mth.clamp(distance * (float)factor, 0.8F, 16.0F);
   }

   public static float yaw() {
      return yaw;
   }

   public static float pitch() {
      return pitch;
   }

   public static Vec3 eye(Vec3 target) {
      double y = Math.toRadians(yaw);
      double p = Math.toRadians(pitch);
      Vec3 forward = new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
      return target.subtract(forward.scale(distance));
   }
}

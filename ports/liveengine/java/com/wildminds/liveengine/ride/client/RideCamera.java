package com.wildminds.liveengine.ride.client;

import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.LockComponent;
import com.wildminds.liveengine.config.RideSettings;
import com.wildminds.liveengine.network.ControlMessageLock;
import com.wildminds.liveengine.network.FaunaNetwork;
import com.wildminds.liveengine.platform.event.CameraAngles;
import com.wildminds.liveengine.ride.flight.rotation.FaunaCameraState;

public final class RideCamera {
   private static final double LOCK_CONE = 30.0;
   private static final double LOCK_RANGE = 64.0;
   private static final double LAG = 0.25;
   private static final double MIN_SWING = 0.15;
   private static boolean free;
   private static boolean asked;
   private static boolean steering;
   private static boolean wasHolding;
   private static float weight;
   private static double rate;
   private static float yaw;
   private static float pitch;
   private static long lastNanos;
   private static double fov = 70.0;
   private static boolean armed;

   private RideCamera() {
   }

   public static boolean toggleLock() {
      armed = !armed;
      if (!armed && asked) {
         FaunaNetwork.sendToServer(new ControlMessageLock(-1));
         asked = false;
      }

      return armed;
   }

   public static void press(Minecraft mc, FaunaBase body) {
      Entity picked = armed ? pick(mc, body) : null;
      if (picked != null) {
         FaunaNetwork.sendToServer(new ControlMessageLock(picked.getId()));
         asked = true;
      }

      free = true;
   }

   public static void release() {
      free = false;
      if (asked) {
         FaunaNetwork.sendToServer(new ControlMessageLock(-1));
      }

      asked = false;
   }

   public static void reset() {
      if (asked) {
         FaunaNetwork.sendToServer(new ControlMessageLock(-1));
      }

      asked = false;
      free = false;
      steering = false;
      weight = 0.0F;
      wasHolding = false;
   }

   public static boolean turnsView(FaunaBase body) {
      return free && LockComponent.targetOf(body) == null;
   }

   @Nullable
   public static float[] view() {
      return steering ? new float[]{yaw, pitch} : null;
   }

   public static void turn(float yawStep, float pitchStep) {
      yaw = Mth.wrapDegrees(yaw + yawStep);
      pitch = Mth.clamp(pitch + pitchStep, -89.0F, 89.0F);
   }

   public static void fov(double value) {
      fov = value;
   }

   public static void angles(CameraAngles event, FaunaBase body) {
      long now = System.nanoTime();
      double dt = lastNanos == 0L ? 0.016666666666666666 : (now - lastNanos) / 1.0E9;
      lastNanos = now;
      if (dt <= 0.0 || dt > 0.1) {
         dt = 0.016666666666666666;
      }

      Minecraft mc = Minecraft.getInstance();
      Entity target = LockComponent.targetOf(body);
      boolean holding = (free || target != null) && !FaunaCameraState.isThirdPersonReverse();
      if (holding || steering) {
         float naturalYaw = event.getYaw();
         float naturalPitch = event.getPitch();
         float naturalRoll = event.getRoll();
         if (!steering) {
            yaw = naturalYaw;
            pitch = Mth.clamp(naturalPitch, -89.0F, 89.0F);
            weight = 0.0F;
            wasHolding = !holding;
            steering = true;
         }

         if (target != null && mc.player != null) {
            Vec3 from = mc.player.getEyePosition(event.getPartialTick());
            Vec3 to = target.getPosition(event.getPartialTick()).add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(from);
            if (to.lengthSqr() > 1.0E-8) {
               float wantYaw = (float)(Mth.atan2(to.z, to.x) * 180.0F / (float)Math.PI) - 90.0F;
               float wantPitch = (float)(-(Mth.atan2(to.y, to.horizontalDistance()) * 180.0F / (float)Math.PI));
               double alpha = 1.0 - Math.exp(-dt / 0.25);
               yaw = Mth.wrapDegrees((float)(yaw + Mth.wrapDegrees(wantYaw - yaw) * alpha));
               pitch = Mth.clamp((float)(pitch + (wantPitch - pitch) * alpha), -89.0F, 89.0F);
            }
         }

         Quaternionf held = new Quaternionf().rotationYXZ((float) Math.PI - yaw * (float) (Math.PI / 180.0), -pitch * (float) (Math.PI / 180.0), 0.0F);
         Quaternionf natural = FaunaCameraState.getOrientationQuaternion();
         if (holding != wasHolding) {
            wasHolding = holding;
            Quaternionf home = natural != null
               ? natural
               : new Quaternionf().rotationYXZ((float) Math.PI - naturalYaw * (float) (Math.PI / 180.0), -naturalPitch * (float) (Math.PI / 180.0), 0.0F);
            double degrees = Math.toDegrees(2.0 * Math.acos(Math.min(1.0, (double)Math.abs(home.dot(held)))));
            if (natural == null) {
               degrees = Math.max(degrees, (double)Math.abs(naturalRoll));
            }

            double seconds = RideSettings.getViewSwingSeconds() * degrees / 90.0;
            rate = 1.0 / Math.max(0.15, seconds);
         }

         weight = Mth.clamp(weight + (float)(dt * rate) * (holding ? 1.0F : -1.0F), 0.0F, 1.0F);
         if (!holding && weight <= 0.0F) {
            steering = false;
         } else {
            float share = weight * weight * (3.0F - 2.0F * weight);
            if (natural != null) {
               Quaternionf view = new Quaternionf(natural).slerp(held, share);
               Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F).rotate(view);
               float viewYaw = (float)(Mth.atan2(look.z(), look.x()) * 180.0F / (float)Math.PI) - 90.0F;
               float viewPitch = (float)(-(Mth.atan2(look.y(), Math.sqrt(look.x() * look.x() + look.z() * look.z())) * 180.0F / (float)Math.PI));
               float viewRoll = naturalRoll * (1.0F - share);
               event.setYaw(viewYaw);
               event.setPitch(viewPitch);
               event.setRoll(viewRoll);
               FaunaCameraState.setStableAngles(viewYaw, viewPitch, viewRoll);
               FaunaCameraState.setOrientationQuaternion(view);
            } else {
               event.setYaw(naturalYaw + Mth.wrapDegrees(yaw - naturalYaw) * share);
               event.setPitch(naturalPitch + (pitch - naturalPitch) * share);
               event.setRoll(naturalRoll * (1.0F - share));
            }
         }
      }
   }

   @Nullable
   private static Entity pick(Minecraft mc, FaunaBase body) {
      if (mc.level != null && mc.player != null) {
         Camera camera = mc.gameRenderer.getMainCamera();
         if (!camera.isInitialized()) {
            return null;
         } else {
            Vec3 origin = camera.getPosition();
            Vec3 look = new Vec3(camera.getLookVector());
            Entity best = null;
            double bestAngle = 30.0;

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof LivingEntity living
                  && living.isAlive()
                  && entity != mc.player
                  && entity != body
                  && !entity.isSpectator()
                  && entity.getVehicle() != body
                  && !entity.isInvisibleTo(mc.player)) {
                  Vec3 rel = entity.getBoundingBox().getCenter().subtract(origin);
                  double distance = rel.length();
                  if (!(distance < 0.01) && !(distance > 64.0)) {
                     double angle = Math.toDegrees(Math.acos(Mth.clamp(rel.dot(look) / distance, -1.0, 1.0)));
                     if (angle < bestAngle) {
                        bestAngle = angle;
                        best = entity;
                     }
                  }
               }
            }

            return best;
         }
      } else {
         return null;
      }
   }

   @Nullable
   public static double[] project(Vec3 point, int w, int h) {
      Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      if (camera.isInitialized() && h > 0) {
         Vec3 rel = point.subtract(camera.getPosition());
         double z = rel.dot(new Vec3(camera.getLookVector()));
         double x = -rel.dot(new Vec3(camera.getLeftVector()));
         double y = rel.dot(new Vec3(camera.getUpVector()));
         if (z < 0.05) {
            return new double[]{w * 0.5 - Math.signum(x) * w, h * 0.5 + Math.signum(y) * h, 0.0};
         } else {
            double tanHalf = Math.tan(Math.toRadians(fov) * 0.5);
            double sx = (x / z / tanHalf / ((double)w / h) + 1.0) * 0.5 * w;
            double sy = (1.0 - y / z / tanHalf) * 0.5 * h;
            return new double[]{sx, sy, sx >= 0.0 && sx <= w && sy >= 0.0 && sy <= h ? 1.0 : 0.0};
         }
      } else {
         return null;
      }
   }
}

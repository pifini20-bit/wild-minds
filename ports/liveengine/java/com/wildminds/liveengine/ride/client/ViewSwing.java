package com.wildminds.liveengine.ride.client;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.config.RideSettings;
import com.wildminds.liveengine.platform.event.CameraAngles;
import com.wildminds.liveengine.ride.flight.rotation.FaunaCameraState;

final class ViewSwing {
   private static final double MIN_SWING = 0.15;
   private static boolean primed;
   private static boolean wasFlightView;
   private static final Quaternionf last = new Quaternionf();
   private static float lastRoll;
   private static Quaternionf from;
   private static float fromRoll;
   private static float weight = 1.0F;
   private static double rate;
   private static long lastNanos;

   private ViewSwing() {
   }

   static void reset() {
      primed = false;
      from = null;
      weight = 1.0F;
   }

   static void angles(CameraAngles event) {
      long now = System.nanoTime();
      double dt = lastNanos == 0L ? 0.016666666666666666 : (now - lastNanos) / 1.0E9;
      lastNanos = now;
      if (dt <= 0.0 || dt > 0.1) {
         dt = 0.016666666666666666;
      }

      Quaternionf flight = FaunaCameraState.getOrientationQuaternion();
      boolean flightView = flight != null;
      Quaternionf target = flightView ? new Quaternionf(flight) : held(event.getYaw(), event.getPitch());
      float targetRoll = event.getRoll();
      if (FaunaCameraState.isThirdPersonReverse()) {
         from = null;
      } else if (primed && flightView != wasFlightView) {
         from = new Quaternionf(last);
         fromRoll = lastRoll;
         double degrees = Math.toDegrees(2.0 * Math.acos(Math.min(1.0, (double)Math.abs(from.dot(target)))));
         double seconds = RideSettings.getViewSwingSeconds() * degrees / 90.0;
         rate = 1.0 / Math.max(0.15, seconds);
         weight = 0.0F;
      }

      wasFlightView = flightView;
      primed = true;
      if (from == null) {
         last.set(target);
         lastRoll = targetRoll;
      } else {
         weight = Mth.clamp(weight + (float)(dt * rate), 0.0F, 1.0F);
         float share = weight * weight * (3.0F - 2.0F * weight);
         Quaternionf view = new Quaternionf(from).slerp(target, share);
         Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F).rotate(view);
         float viewYaw = (float)(Mth.atan2(look.z(), look.x()) * 180.0F / (float)Math.PI) - 90.0F;
         float viewPitch = (float)(-(Mth.atan2(look.y(), Math.sqrt(look.x() * look.x() + look.z() * look.z())) * 180.0F / (float)Math.PI));
         float viewRoll = Mth.lerp(share, fromRoll, targetRoll);
         event.setYaw(viewYaw);
         event.setPitch(viewPitch);
         event.setRoll(viewRoll);
         FaunaCameraState.setStableAngles(viewYaw, viewPitch, viewRoll);
         FaunaCameraState.setOrientationQuaternion(view);
         last.set(view);
         lastRoll = viewRoll;
         if (weight >= 1.0F) {
            from = null;
         }
      }
   }

   private static Quaternionf held(float yaw, float pitch) {
      return new Quaternionf().rotationYXZ((float) Math.PI - yaw * (float) (Math.PI / 180.0), -pitch * (float) (Math.PI / 180.0), 0.0F);
   }
}

package com.wildminds.liveengine.anim.core.axial;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

public final class HeadSteady {
   private final Quaterniond held = new Quaterniond();
   private final Vector3d spin = new Vector3d();
   private final Quaterniond offNow = new Quaterniond();
   private final Quaterniond offBefore = new Quaterniond();
   private boolean primed;

   public void reset() {
      this.primed = false;
      this.spin.zero();
      this.offNow.identity();
      this.offBefore.identity();
   }

   public void step(Quaterniondc goal, double frequency, double damping, double reach) {
      this.offBefore.set(this.offNow);
      if (this.primed && frequency > 0.0) {
         double w = (Math.PI * 2) * frequency / 20.0;
         int steps = Math.max(1, (int)Math.ceil(w / 0.25));
         double ws = w / steps;

         for (int n = 0; n < steps; n++) {
            Vector3d error = rotationVector(new Quaterniond(goal).mul(new Quaterniond(this.held).conjugate()));
            this.spin.mul(1.0 - Math.min(1.0, 2.0 * damping * ws)).add(error.mul(ws * ws));
            this.held.premul(exp(this.spin)).normalize();
         }

         Quaterniond off = new Quaterniond(this.held).mul(new Quaterniond(goal).conjugate());
         Vector3d v = rotationVector(off);
         double angle = v.length();
         if (angle > 1.0E-9) {
            double kept = Math.min(angle, reach);
            if (kept < angle) {
               v.mul(kept / angle);
               off = exp(v);
               this.held.set(off).mul(goal);
               this.spin.mul(kept / angle);
            }
         }

         this.offNow.set(off);
      } else {
         this.held.set(goal);
         this.spin.zero();
         this.offNow.identity();
         this.primed = true;
      }
   }

   public Quaterniond offset(float partialTick, Quaterniond dest) {
      return this.offBefore.slerp(this.offNow, partialTick, dest);
   }

   static Vector3d rotationVector(Quaterniond q) {
      Quaterniond u = new Quaterniond(q);
      if (u.w < 0.0) {
         u.set(-u.x, -u.y, -u.z, -u.w);
      }

      double s = Math.sqrt(u.x * u.x + u.y * u.y + u.z * u.z);
      if (s < 1.0E-12) {
         return new Vector3d(2.0 * u.x, 2.0 * u.y, 2.0 * u.z);
      } else {
         double angle = 2.0 * Math.atan2(s, u.w);
         return new Vector3d(u.x, u.y, u.z).mul(angle / s);
      }
   }

   static Quaterniond exp(Vector3d v) {
      double angle = v.length();
      return angle < 1.0E-12
         ? new Quaterniond(v.x * 0.5, v.y * 0.5, v.z * 0.5, 1.0).normalize()
         : new Quaterniond().fromAxisAngleRad(v.x / angle, v.y / angle, v.z / angle, angle);
   }
}

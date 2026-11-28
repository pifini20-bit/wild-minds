package com.wildminds.liveengine.fauna.behavior;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.MoveMode;
import com.wildminds.liveengine.fauna.api.Wings;
import com.wildminds.liveengine.fauna.debug.RescueLog;

public final class Rescue implements Behavior {
   @Nullable
   private Vec3 ownerWas;
   @Nullable
   private Vec3 bodyWas;
   private long ownerWasAt;
   private Vec3 ownerGoing = Vec3.ZERO;
   private double pace;
   @Nullable
   private Vec3 aimed;
   private boolean settling;
   private long nextAlight;
   private long carriedSince;

   @Override
   public void tick(AnimalHandle handle, MoveVerbs move, long now) {
      Halter halter = Halter.of(handle);
      boolean flying = handle.currentMode() == MoveMode.AIR;
      if (halter.holdsOwner()) {
         this.settle(handle, halter, move, flying, now);
      } else {
         Vec3 owner = halter.ownerPosition();
         if (owner != null) {
            Vec3 going = handle.bodyPosition().subtract(this.bodyWas == null ? handle.bodyPosition() : this.bodyWas);
            this.watch(handle, owner, now);
            RescueLog.flight(now, handle.currentMode().name(), owner.subtract(handle.bodyPosition()), this.ownerGoing, this.pace);
            halter.reachForOwner();
            if (!flying) {
               halter.liftOff();
            } else {
               Vec3 at = handle.bodyPosition();
               Vec3 meet = this.meeting(handle, at, owner);
               Vec3 line = meet.subtract(at);
               if (!(line.lengthSqr() < 1.0)) {
                  boolean lined = going.lengthSqr() > 1.0E-4 && going.normalize().dot(line.normalize()) >= 0.7;
                  double circle = Math.max(this.pace, 0.5) / Math.toRadians(handle.turnRateDegrees(this.pace));
                  if (owner.subtract(at).horizontalDistance() <= Math.max(circle, 10.0)) {
                     halter.surge(false);
                     double clear = Wings.of(handle).landHeightUnder(at) + 6.0;
                     Vec3 under = new Vec3(owner.x, Math.max(clear, at.y + 4.0), owner.z);
                     if (this.aimed == null || this.aimed.distanceTo(under) >= 2.0) {
                        this.aimed = under;
                        move.hoverAt(under);
                     }
                  } else {
                     boolean boost = lined || line.horizontalDistance() > circle;
                     halter.surge(boost);
                     float urgency = boost ? 1.0F : 0.3F;
                     if (this.aimed == null || !(this.aimed.distanceTo(meet) < 2.0) || move.idle()) {
                        this.aimed = meet;
                        Vec3 past = meet.add(line.normalize().scale(24.0));
                        if (!move.through(List.of(at, meet, past), urgency) && !move.through(List.of(at, meet), urgency)) {
                           move.cruise(BlockPos.containing(meet), urgency);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void settle(AnimalHandle handle, Halter halter, MoveVerbs move, boolean flying, long now) {
      halter.surge(false);
      if (!this.settling) {
         this.settling = true;
         this.carriedSince = now;
         move.stop();
      }

      if (!flying) {
         move.stop();
         halter.setOwnerDown();
      } else if (move.idle() || now >= this.nextAlight) {
         this.nextAlight = now + 40L;
         if (now - this.carriedSince >= 300L) {
            move.hoverAt(handle.bodyPosition().subtract(0.0, 12.0, 0.0));
         } else {
            move.alight(0.5F);
         }
      }
   }

   private void watch(AnimalHandle handle, Vec3 owner, long now) {
      Vec3 at = handle.bodyPosition();
      if (this.ownerWas != null && now > this.ownerWasAt) {
         double ticks = now - this.ownerWasAt;
         this.ownerGoing = owner.subtract(this.ownerWas).scale(1.0 / ticks);
         this.pace = at.distanceTo(this.bodyWas) / ticks;
      }

      this.ownerWas = owner;
      this.bodyWas = at;
      this.ownerWasAt = now;
   }

   private Vec3 meeting(AnimalHandle handle, Vec3 at, Vec3 owner) {
      double speed = Math.max(this.pace, handle.topSpeed(MoveMode.AIR));
      Vec3 meet = owner.add(this.ownerGoing.scale(meetingTime(owner.subtract(at), this.ownerGoing, speed)));
      double floor = Wings.of(handle).landHeightUnder(meet) + 3.0;
      return meet.y < floor ? new Vec3(meet.x, floor, meet.z) : meet;
   }

   static double meetingTime(Vec3 gap, Vec3 going, double speed) {
      double a = going.lengthSqr() - speed * speed;
      double b = 2.0 * gap.dot(going);
      double c = gap.lengthSqr();
      double closest = going.lengthSqr() < 1.0E-6 ? 0.0 : Math.max(0.0, -gap.dot(going) / going.lengthSqr());
      double t = closest;
      if (Math.abs(a) < 1.0E-6) {
         if (b < 0.0) {
            t = -c / b;
         }
      } else {
         double disc = b * b - 4.0 * a * c;
         if (disc >= 0.0) {
            double root = Math.sqrt(disc);
            double low = Math.min((-b - root) / (2.0 * a), (-b + root) / (2.0 * a));
            double high = Math.max((-b - root) / (2.0 * a), (-b + root) / (2.0 * a));
            if (low >= 0.0) {
               t = low;
            } else if (high >= 0.0) {
               t = high;
            }
         }
      }

      return Math.min(t, 60.0);
   }

   @Override
   public void stop(AnimalHandle handle, MoveVerbs move, long now) {
      Halter halter = Halter.of(handle);
      halter.surge(false);
      halter.stopReaching();
      this.ownerWas = null;
      this.bodyWas = null;
      this.pace = 0.0;
      this.ownerGoing = Vec3.ZERO;
      this.aimed = null;
      this.settling = false;
      this.nextAlight = 0L;
   }
}

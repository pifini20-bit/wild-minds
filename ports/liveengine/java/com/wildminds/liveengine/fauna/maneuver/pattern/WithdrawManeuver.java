package com.wildminds.liveengine.fauna.maneuver.pattern;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.maneuver.Ground;
import com.wildminds.liveengine.fauna.maneuver.Maneuver;
import com.wildminds.liveengine.fauna.maneuver.Subject;
import com.wildminds.liveengine.fauna.maneuver.Waypoints;

public final class WithdrawManeuver extends TargetedManeuver {
   private final double demanded;
   private final double hopMax;
   private final boolean run;
   @Nullable
   private Vec3 hop;

   public WithdrawManeuver(Subject subject, double demanded, float speed) {
      this(subject, demanded, speed, 16.0);
   }

   public WithdrawManeuver(Subject subject, double demanded, float speed, double hopMax) {
      this(subject, demanded, speed, hopMax, true);
   }

   public WithdrawManeuver(Subject subject, double demanded, float speed, double hopMax, boolean run) {
      super(subject, demanded, demanded, speed);
      this.demanded = demanded;
      this.hopMax = hopMax;
      this.run = run;
   }

   public double demanded() {
      return this.demanded;
   }

   public double hopMax() {
      return this.hopMax;
   }

   @Override
   public void begin(AnimalHandle handle, Waypoints move) {
      this.budgetFor(Math.min(this.demanded, this.hopMax));
   }

   @Override
   public boolean running(AnimalHandle handle) {
      return this.run;
   }

   @Override
   public Maneuver.Status tick(AnimalHandle handle, Waypoints move) {
      if (this.routeFailed(move)) {
         return Maneuver.Status.FAILED;
      } else {
         double d = this.distance(handle);
         if (d >= this.demanded + 1.5 && this.ticks >= 10) {
            return Maneuver.Status.SUCCEEDED;
         } else {
            if (this.hop == null || this.at(handle, this.hop)) {
               Vec3 next = this.fanAway(handle, d);
               if (next == null) {
                  return this.blocked(handle) ? Maneuver.Status.FAILED : Maneuver.Status.RUNNING;
               }

               this.unblocked();
               this.hop = next;
               this.releaseSteering();
               this.budgetFor(Math.sqrt(Ground.flatDistSq(handle.bodyPosition(), next)));
            }

            this.steer(move, this.hop, this.speed);
            return this.stalled(Math.sqrt(Ground.flatDistSq(handle.bodyPosition(), this.hop))) ? Maneuver.Status.FAILED : Maneuver.Status.RUNNING;
         }
      }
   }

   @Nullable
   private Vec3 fanAway(AnimalHandle handle, double d) {
      Vec3 away = Ground.bearing(handle, this.subject.estimate(), handle.bodyPosition());
      double hopLength = Math.min(this.hopMax, Math.max(this.demanded - d, 1.5));
      List<Vec3> fan = Ground.fan(handle.bodyPosition(), away, hopLength, 4, 30.0);
      return Ground.bestFit(handle, fan, Ground.airborne(handle), List.of(this.subject.estimate()));
   }
}

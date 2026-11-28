package com.wildminds.liveengine.fauna.maneuver.pattern;

import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.maneuver.Ground;
import com.wildminds.liveengine.fauna.maneuver.Maneuver;
import com.wildminds.liveengine.fauna.maneuver.Subject;
import com.wildminds.liveengine.fauna.maneuver.Waypoints;

public abstract class TargetedManeuver extends Maneuver {
   protected Subject subject;
   protected final double min;
   protected final double max;
   protected final float speed;
   private double best = Double.MAX_VALUE;
   private int allowance;

   public final double reach() {
      return this.min;
   }

   public float pace() {
      return this.speed;
   }

   protected TargetedManeuver(Subject subject, double min, double max, float speed) {
      this.subject = subject;
      this.min = min;
      this.max = max;
      this.speed = speed;
   }

   public final void refresh(Subject fresh) {
      if (fresh.id().equals(this.subject.id())) {
         this.subject = fresh;
      }
   }

   protected double distance(AnimalHandle handle) {
      return Math.sqrt(Ground.flatDistSq(handle.bodyPosition(), this.subject.estimate()));
   }

   protected Vec3 aim(AnimalHandle handle) {
      return this.subject.flatEstimate(handle.bodyPosition().y);
   }

   protected void budgetFor(double legBlocks) {
      this.best = Double.MAX_VALUE;
      this.allowance = Math.max(10, (int)Math.ceil(legBlocks * 6.0));
   }

   protected boolean stalled(double distanceToGoal) {
      if (distanceToGoal < this.best - 0.35) {
         this.best = distanceToGoal;
         return false;
      } else {
         return --this.allowance <= 0;
      }
   }

   protected boolean at(AnimalHandle handle, Vec3 point) {
      return Ground.flatDistSq(handle.bodyPosition(), point) <= Ground.arrivalTolerance(handle) * Ground.arrivalTolerance(handle);
   }

   protected boolean routeFailed(Waypoints move) {
      return move.failed();
   }
}

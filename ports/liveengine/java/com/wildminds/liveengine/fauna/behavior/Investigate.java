package com.wildminds.liveengine.fauna.behavior;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.PoseFlag;

public final class Investigate implements Behavior {
   @Nullable
   private Vec3 point;
   private boolean looked;
   private int lookAbout;
   private long arrivedAt = Long.MIN_VALUE;

   public void lookAt(@Nullable Vec3 where) {
      this.lookAt(where, 0);
   }

   public void lookAt(@Nullable Vec3 where, int lookAbout) {
      if (where == null || !where.equals(this.point)) {
         this.arrivedAt = Long.MIN_VALUE;
      }

      this.point = where;
      this.lookAbout = lookAbout;
   }

   public boolean takeLooked() {
      boolean was = this.looked;
      this.looked = false;
      return was;
   }

   @Override
   public void tick(AnimalHandle handle, MoveVerbs move, long now) {
      if (this.point != null) {
         double gap = this.point.distanceTo(handle.bodyPosition());
         double seenRange = 9.0;
         boolean closeEnough = gap <= 3.0 || gap <= seenRange && handle.lineOfSight(handle.eyePosition(), this.point);
         if (closeEnough) {
            if (this.arrivedAt == Long.MIN_VALUE) {
               this.arrivedAt = now;
            }

            handle.applyLook(now - this.arrivedAt < 1L ? this.point : null);
            handle.setPose(PoseFlag.ALERT, true);
            move.stop();
            if (now - this.arrivedAt >= this.lookAbout) {
               this.looked = true;
            }
         } else {
            this.arrivedAt = Long.MIN_VALUE;
            handle.setPose(PoseFlag.ALERT, true);
            handle.applyLook(this.point);
            move.goTo(BlockPos.containing(this.point), 1.0F);
         }
      }
   }

   @Override
   public void stop(AnimalHandle handle, MoveVerbs move, long now) {
      handle.setPose(PoseFlag.ALERT, false);
      handle.applyLook(null);
      this.point = null;
      this.looked = false;
      this.arrivedAt = Long.MIN_VALUE;
   }
}

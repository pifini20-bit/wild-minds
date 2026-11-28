package com.wildminds.liveengine.fauna.behavior;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Gullet;
import com.wildminds.liveengine.fauna.api.PoseFlag;

public final class Forage implements Behavior {
   @Nullable
   private UUID lead;
   @Nullable
   private Vec3 itemAt;
   @Nullable
   private Vec3 pileAt;
   private boolean edible;
   private int dwell;
   private boolean arrived;
   @Nullable
   private UUID refused;
   private boolean routeFailed;
   private boolean wanted;

   public void fetch(@Nullable UUID id, @Nullable Vec3 at, @Nullable Vec3 pile, boolean isFood) {
      this.fetch(id, at, pile, isFood, false);
   }

   public void fetch(@Nullable UUID id, @Nullable Vec3 at, @Nullable Vec3 pile, boolean isFood, boolean wanted) {
      if (id == null || !id.equals(this.lead)) {
         this.dwell = 0;
         this.arrived = false;
      }

      this.lead = id;
      this.itemAt = at;
      this.pileAt = pile;
      this.edible = isFood;
      this.wanted = wanted;
   }

   public void noteFailure(boolean failed) {
      this.routeFailed = failed;
   }

   @Nullable
   public UUID takeRefused() {
      UUID was = this.refused;
      this.refused = null;
      return was;
   }

   @Override
   public void tick(AnimalHandle handle, MoveVerbs move, long now) {
      if (this.lead != null && this.itemAt != null && this.pileAt != null) {
         if (handle.endowed(Gullet.class).map(Gullet::chewing).orElse(false)) {
            handle.applyLook(this.itemAt);
            move.stop();
         } else {
            double reach = handle.bounds().getXsize() * 2.0;
            double leave = this.arrived ? reach + handle.bounds().getXsize() * 0.5 : reach;
            this.arrived = this.itemAt.distanceTo(handle.bodyPosition()) <= leave;
            if (this.arrived) {
               handle.applyLook(this.itemAt);
               if (!handle.endowed(Gullet.class).map(gullet -> gullet.present(this.lead)).orElse(true)) {
                  move.stop();
                  this.refused = this.lead;
               } else if (this.wanted) {
                  boolean taken = handle.endowed(Gullet.class).map(gullet -> gullet.takeItem(this.lead)).orElse(false);
                  move.stop();
                  if (!taken) {
                     this.refused = this.lead;
                  }
               } else if (this.edible) {
                  handle.endowed(Gullet.class).ifPresent(gullet -> gullet.eatItem(this.lead));
                  move.stop();
               } else {
                  handle.setPose(PoseFlag.ALERT, true);
                  move.stop();
                  if (++this.dwell >= 150) {
                     this.refused = this.lead;
                  }
               }
            } else if (this.routeFailed) {
               this.refused = this.lead;
            } else {
               move.goTo(BlockPos.containing(this.pileAt), 1.0F);
            }
         }
      }
   }

   @Override
   public void stop(AnimalHandle handle, MoveVerbs move, long now) {
      handle.setPose(PoseFlag.ALERT, false);
      handle.applyLook(null);
      this.lead = null;
      this.itemAt = null;
      this.pileAt = null;
      this.dwell = 0;
      this.arrived = false;
   }
}

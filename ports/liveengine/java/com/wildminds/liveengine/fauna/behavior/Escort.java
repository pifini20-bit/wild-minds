package com.wildminds.liveengine.fauna.behavior;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.MoveMode;

public final class Escort implements Behavior {
   @Nullable
   private UUID friendId;
   @Nullable
   private Vec3 estimate;
   private boolean catchingUp;

   public void accompany(@Nullable UUID id, @Nullable Vec3 believedPosition) {
      this.friendId = id;
      this.estimate = believedPosition;
   }

   @Override
   public void tick(AnimalHandle handle, MoveVerbs move, long now) {
      if (this.friendId != null && this.estimate != null) {
         double reach = handle.bounds().getXsize() + 3.0;
         double ring = reach * 2.0;
         double gap = this.estimate.distanceTo(handle.bodyPosition());
         this.catchingUp = this.catchingUp ? gap > reach : gap > ring;
         if (this.catchingUp) {
            move.goTo(BlockPos.containing(this.estimate), 1.0F);
         } else if (handle.currentMode() == MoveMode.AIR) {
            move.alight(1.0F);
         } else {
            move.escort(this.friendId, reach, ring, 1.0F);
         }
      }
   }

   @Override
   public void stop(AnimalHandle handle, MoveVerbs move, long now) {
      this.friendId = null;
      this.estimate = null;
      this.catchingUp = false;
   }
}

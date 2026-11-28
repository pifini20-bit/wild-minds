package com.wildminds.liveengine.fauna.behavior;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Halter;

public final class Bring implements Behavior {
   @Nullable
   private Vec3 ownerAt;

   public void owner(@Nullable Vec3 at) {
      this.ownerAt = at;
   }

   @Override
   public void tick(AnimalHandle handle, MoveVerbs move, long now) {
      Halter halter = Halter.of(handle);
      double reach = handle.bounds().getXsize() + 1.5;
      if (halter.carriesGift()) {
         if (this.ownerAt != null) {
            if (handle.bodyPosition().distanceTo(this.ownerAt) <= reach) {
               move.stop();
               halter.layGift(this.ownerAt);
            } else {
               move.goTo(BlockPos.containing(this.ownerAt), 0.8F);
            }
         }
      } else {
         Vec3 gift = halter.giftInSight();
         if (gift != null) {
            if (!(handle.bodyPosition().distanceTo(gift) <= reach) || !halter.takeGift()) {
               move.goTo(BlockPos.containing(gift), 0.8F);
            }
         }
      }
   }

   @Override
   public void stop(AnimalHandle handle, MoveVerbs move, long now) {
      this.ownerAt = null;
   }
}

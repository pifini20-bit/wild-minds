package com.wildminds.liveengine.fauna.behavior;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.PoseFlag;

public final class Warn implements Behavior {
   @Nullable
   private UUID at;
   @Nullable
   private Vec3 where;

   public void faceUp(@Nullable UUID id, @Nullable Vec3 estimate) {
      this.at = id;
      this.where = estimate;
   }

   @Nullable
   public UUID facing() {
      return this.at;
   }

   @Override
   public void tick(AnimalHandle handle, MoveVerbs move, long now) {
      if (this.at != null && this.where != null) {
         move.stop();
         handle.setPose(PoseFlag.POSTURING, true);
         handle.applyLook(this.where);
      }
   }

   @Override
   public void stop(AnimalHandle handle, MoveVerbs move, long now) {
      handle.setPose(PoseFlag.POSTURING, false);
      handle.applyLook(null);
      this.at = null;
      this.where = null;
   }
}

package com.wildminds.liveengine.fauna.nature;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.arbiter.Arbiter;
import com.wildminds.liveengine.fauna.behavior.Obey;
import com.wildminds.liveengine.fauna.drive.RestDrive;
import com.wildminds.liveengine.fauna.drive.ThreatDrive;
import com.wildminds.liveengine.fauna.maneuver.Ground;

public final class ObeyHandoff implements Handoff {
   private final Obey obey;

   public ObeyHandoff(Obey obey) {
      this.obey = obey;
   }

   @Override
   public void brief(HandoffContext ctx) {
      AnimalHandle handle = ctx.handle();
      UUID ownerId = Halter.of(handle).ownerId();
      this.obey.holdPostWithin(Ground.arrivalTolerance(handle));
      this.obey.ownerCrouching(Halter.of(handle).ownerCrouching());
      float rest = RestDrive.drowsiness(ctx.drives());
      this.obey.drowsy(rest > 0.02F && ThreatDrive.fear(ctx.drives()) < Arbiter.preemptBarrier(rest));
      this.obey
         .ordered(
            Halter.of(handle).order(),
            ownerId,
            Halter.of(handle).ownerPosition(),
            post(handle, ctx.knowledge().obedience().post()),
            ownerId != null && Halter.of(handle).riddenBy(ownerId)
         );
   }

   @Nullable
   private static Vec3 post(AnimalHandle handle, @Nullable Vec3 kept) {
      return kept == null ? null : handle.placeNow(kept);
   }
}

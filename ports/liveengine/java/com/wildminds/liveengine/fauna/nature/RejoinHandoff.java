package com.wildminds.liveengine.fauna.nature;

import com.wildminds.liveengine.fauna.behavior.Rejoin;
import com.wildminds.liveengine.fauna.drive.PackDrive;

public final class RejoinHandoff implements Handoff {
   private final Rejoin rejoin;

   public RejoinHandoff(Rejoin rejoin) {
      this.rejoin = rejoin;
   }

   @Override
   public void brief(HandoffContext ctx) {
      this.rejoin.gatherAt(PackDrive.centroid(ctx.drives()), ctx.drives().flockRadius());
   }
}

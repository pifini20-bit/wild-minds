package com.wildminds.liveengine.fauna.nature;

import com.wildminds.liveengine.fauna.behavior.Flee;
import com.wildminds.liveengine.fauna.drive.ThreatDrive;

public final class FleeHandoff implements Handoff {
   private final Flee flee;

   public FleeHandoff(Flee flee) {
      this.flee = flee;
   }

   @Override
   public void brief(HandoffContext ctx) {
      this.flee.avoid(ThreatDrive.threatPoints(ctx.drives()), ThreatDrive.leadThreat(ctx.drives()));
   }
}

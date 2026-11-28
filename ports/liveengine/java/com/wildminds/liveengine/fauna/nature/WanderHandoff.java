package com.wildminds.liveengine.fauna.nature;

import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.behavior.Wander;
import com.wildminds.liveengine.fauna.know.Herd;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.move.MoveTuning;

public final class WanderHandoff implements Handoff {
   private final Wander wander;

   public WanderHandoff(Wander wander) {
      this.wander = wander;
   }

   @Override
   public void brief(HandoffContext ctx) {
      AnimalHandle handle = ctx.handle();
      Iterable<Representation> known = ctx.knowledge().all();
      this.wander
         .configure(
            ctx.regard(),
            ctx.ambientRange(),
            ctx.aloft(),
            MoveTuning.skyClearance(handle.bounds().getXsize()),
            MoveTuning.cruiseCeiling(handle.bounds().getXsize()),
            ctx.withinReach(),
            Herd.heading(known, ctx.age(), 0.05),
            Herd.movingShare(known, ctx.age(), 0.05)
         );
   }
}

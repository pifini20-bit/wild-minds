package com.wildminds.liveengine.fauna.nature;

import com.wildminds.liveengine.fauna.api.MoveMode;
import com.wildminds.liveengine.fauna.behavior.Buck;
import com.wildminds.liveengine.fauna.identity.Trait;

public final class BuckHandoff implements Handoff {
   private final Buck buck;

   public BuckHandoff(Buck buck) {
      this.buck = buck;
   }

   @Override
   public void brief(HandoffContext ctx) {
      this.buck.ridden(ctx.drives().trait(Trait.ENERGY), ctx.handle().species().movement().allows(MoveMode.AIR));
   }
}

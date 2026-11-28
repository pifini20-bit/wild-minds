package com.wildminds.liveengine.fauna.nature;

import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.behavior.Bring;

public final class BringHandoff implements Handoff {
   private final Bring bring;

   public BringHandoff(Bring bring) {
      this.bring = bring;
   }

   @Override
   public void brief(HandoffContext ctx) {
      this.bring.owner(Halter.of(ctx.handle()).ownerPosition());
   }
}

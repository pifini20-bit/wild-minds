package com.wildminds.liveengine.fauna.nature;

import com.wildminds.liveengine.fauna.behavior.Spar;
import com.wildminds.liveengine.fauna.drive.SparDrive;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.know.Representation;

public final class SparHandoff implements Handoff {
   private final Spar spar;

   public SparHandoff(Spar spar) {
      this.spar = spar;
   }

   @Override
   public void brief(HandoffContext ctx) {
      Knowledge knowledge = ctx.knowledge();
      Representation mate = SparDrive.partner(ctx.drives());
      this.spar
         .bout(
            mate == null ? null : mate.id(),
            mate == null ? null : knowledge.estimate(mate, ctx.age(), ctx.handle().species()),
            mate == null ? 0 : knowledge.courtship().hitsBy(mate.id()),
            ctx.fighter(),
            ctx.boutAgainst(mate)
         );
   }
}

package com.wildminds.liveengine.fauna.nature;

import java.util.UUID;
import javax.annotation.Nullable;
import com.wildminds.liveengine.fauna.behavior.Hunt;
import com.wildminds.liveengine.fauna.drive.PreyDrive;
import com.wildminds.liveengine.fauna.know.Herd;
import com.wildminds.liveengine.fauna.know.Representation;

public final class HuntHandoff implements Handoff {
   private final Hunt hunt;
   @Nullable
   private Representation huntTarget;

   public HuntHandoff(Hunt hunt) {
      this.hunt = hunt;
   }

   @Override
   public void brief(HandoffContext ctx) {
      this.huntTarget = PreyDrive.bestPrey(ctx.drives(), this.huntTarget);
      this.hunt
         .pursue(
            this.huntTarget == null ? null : this.huntTarget.id(),
            this.huntTarget == null ? null : ctx.knowledge().estimate(this.huntTarget, ctx.age(), ctx.handle().species()),
            ctx.fighter(),
            ctx.boutAgainst(this.huntTarget)
         );
      this.hunt.contact(Hunt.inContact(this.huntTarget, ctx.age()));
      this.hunt.patrolWithin(ctx.withinReach(), Herd.heading(ctx.knowledge().all(), ctx.age(), 0.05), ctx.regard());
   }

   @Nullable
   @Override
   public UUID subject() {
      return this.huntTarget == null ? null : this.huntTarget.id();
   }

   @Override
   public void forget(UUID id) {
      if (this.huntTarget != null && this.huntTarget.id().equals(id)) {
         this.huntTarget = null;
      }
   }
}

package com.wildminds.liveengine.fauna.nature;

import java.util.UUID;
import javax.annotation.Nullable;
import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.PoseFlag;
import com.wildminds.liveengine.fauna.behavior.Solicit;
import com.wildminds.liveengine.fauna.drive.BegDrive;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.know.Larder;
import com.wildminds.liveengine.fauna.know.Representation;

public final class SolicitHandoff implements Handoff {
   private final Solicit solicit;
   @Nullable
   private UUID offerTarget;

   public SolicitHandoff(Solicit solicit) {
      this.solicit = solicit;
   }

   @Override
   public void brief(HandoffContext ctx) {
      Knowledge knowledge = ctx.knowledge();
      Larder.Offer offer = BegDrive.bestOffer(ctx.drives(), this.offerTarget);
      this.offerTarget = offer == null ? null : offer.holder();
      Representation holder = this.offerTarget == null ? null : knowledge.about(this.offerTarget);
      boolean asked = holder != null && BegDrive.asksFor(holder, offer);
      this.solicit.carry(asked && holder.asked().engages() == Check.Engagement.TOUCH && !knowledge.courtship().touched(holder.id()) ? PoseFlag.STALKING : null);
      this.solicit
         .ask(
            holder == null ? null : holder.id(),
            holder == null ? null : knowledge.estimate(holder, ctx.age(), ctx.handle().species()),
            holder == null ? 0.0 : (asked ? 4.0 : ctx.standoffFor(holder)),
            holder != null && knowledge.courting(ctx.handle(), holder) && knowledge.courtship().atMount(holder.id(), Halter.of(ctx.handle()).rideable())
         );
   }

   @Nullable
   @Override
   public UUID subject() {
      return this.offerTarget;
   }

   @Override
   public void forget(UUID id) {
      if (id.equals(this.offerTarget)) {
         this.offerTarget = null;
      }
   }
}

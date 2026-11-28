package com.wildminds.liveengine.fauna.nature;

import java.util.UUID;
import javax.annotation.Nullable;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.PoseFlag;
import com.wildminds.liveengine.fauna.behavior.Solicit;
import com.wildminds.liveengine.fauna.debug.MindLog;
import com.wildminds.liveengine.fauna.drive.SniffDrive;
import com.wildminds.liveengine.fauna.know.Crowding;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.know.Representation;

public final class SniffHandoff implements Handoff {
   private final Solicit solicit;
   @Nullable
   private UUID stranger;
   private long arrivedAt = -1L;

   public SniffHandoff(Solicit solicit) {
      this.solicit = solicit;
   }

   @Override
   public void brief(HandoffContext ctx) {
      Representation rep = SniffDrive.subject(ctx.drives());
      UUID id = rep == null ? null : rep.id();
      if (id == null || !id.equals(this.stranger)) {
         this.arrivedAt = -1L;
      }

      this.stranger = id;
      this.solicit.carry(SniffDrive.prowls(ctx.temper()) ? PoseFlag.STALKING : PoseFlag.POSTURING);
      this.solicit.ask(id, rep == null ? null : ctx.knowledge().estimate(rep, ctx.age(), ctx.handle().species()), rep == null ? 0.0 : ctx.standoffFor(rep));
   }

   @Override
   public void debrief(HandoffContext ctx) {
      Representation rep = this.stranger == null ? null : ctx.knowledge().about(this.stranger);
      if (rep != null && atIt(ctx, rep)) {
         if (this.arrivedAt < 0L) {
            this.arrivedAt = ctx.age();
            Halter.of(ctx.handle()).tellSniff(this.stranger);
            this.log(ctx, "SNIFF at it");
         } else if (ctx.age() - this.arrivedAt >= 60L) {
            ctx.knowledge().lookedAt(rep);
            this.arrivedAt = ctx.age();
            this.log(
               ctx,
               String.format(
                  "SNIFF look fam=%.2f curiosity=%.2f", ctx.knowledge().social().of(this.stranger).familiarity(), SniffDrive.curiosity(ctx.drives(), rep)
               )
            );
         }
      } else {
         this.arrivedAt = -1L;
      }
   }

   private void log(HandoffContext ctx, String what) {
      MindLog.event(Knowledge.speciesName(ctx.handle()), ctx.handle().faunaId(), this.stranger, what, ctx.handle().gameTime());
   }

   private static boolean atIt(HandoffContext ctx, Representation rep) {
      double gap = ctx.knowledge().estimate(rep, ctx.age(), ctx.handle().species()).distanceTo(ctx.handle().bodyPosition());
      return gap <= ctx.standoffFor(rep) + Crowding.band(ctx.handle().bounds().getXsize());
   }

   @Override
   public void collectYield(HandoffContext ctx) {
      this.arrivedAt = -1L;
   }

   @Nullable
   @Override
   public UUID subject() {
      return this.stranger;
   }

   @Override
   public void forget(UUID id) {
      if (id.equals(this.stranger)) {
         this.stranger = null;
      }
   }
}

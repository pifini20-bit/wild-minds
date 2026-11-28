package com.wildminds.liveengine.fauna.nature;

import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.behavior.Investigate;
import com.wildminds.liveengine.fauna.debug.MindLog;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.know.Noises;

public final class InvestigateHandoff implements Handoff {
   private final Investigate investigate;
   @Nullable
   private Vec3 point;

   public InvestigateHandoff(Investigate investigate) {
      this.investigate = investigate;
   }

   @Override
   public void brief(HandoffContext ctx) {
      Noises noises = ctx.knowledge().faculty(Noises.class).orElse(null);
      Vec3 next = noises == null ? null : noises.point();
      if (next != null && !next.equals(this.point)) {
         log(ctx, String.format("NOISE investigate %.0f %.0f %.0f count=%.1f", next.x, next.y, next.z, noises.count()));
      }

      this.point = next;
      this.investigate.lookAt(next, Math.round(150.0F * ctx.drives().trait(Trait.BRAVERY)));
   }

   @Override
   public void debrief(HandoffContext ctx) {
      if (this.investigate.takeLooked()) {
         ctx.knowledge().faculty(Noises.class).ifPresent(Noises::cleared);
         log(ctx, "NOISE looked");
      } else if (ctx.routeProvedUnreachable()) {
         ctx.knowledge().faculty(Noises.class).ifPresent(noises -> noises.unreachable(9.0));
         log(ctx, "NOISE out of reach, known");
      }
   }

   private static void log(HandoffContext ctx, String what) {
      MindLog.event(Knowledge.speciesName(ctx.handle()), ctx.handle().faunaId(), null, what, ctx.handle().gameTime());
   }
}

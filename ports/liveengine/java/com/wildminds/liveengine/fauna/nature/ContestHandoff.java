package com.wildminds.liveengine.fauna.nature;

import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.behavior.Contest;
import com.wildminds.liveengine.fauna.behavior.Duel;
import com.wildminds.liveengine.fauna.core.PairSession;
import com.wildminds.liveengine.fauna.drive.DriveContext;
import com.wildminds.liveengine.fauna.drive.RivalDrive;
import com.wildminds.liveengine.fauna.drive.SocialTuning;
import com.wildminds.liveengine.fauna.drive.ThreatDrive;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.Territory;

public final class ContestHandoff implements Handoff {
   private final Contest contest;
   private UUID told;

   public ContestHandoff(Contest contest) {
      this.contest = contest;
   }

   @Override
   public void brief(HandoffContext ctx) {
      Knowledge knowledge = ctx.knowledge();
      AnimalHandle handle = ctx.handle();
      long age = ctx.age();
      Representation rival = RivalDrive.worstRival(ctx.drives());
      boolean housemate = rival != null && Knowledge.household(handle, rival);
      boolean refereed = housemate && ownerAtHand(ctx);
      this.contest.refereed(refereed);
      this.contest.frightened(rival != null && rival.id().equals(ThreatDrive.leadThreat(ctx.drives())));
      this.contest.rivalRunning(rival != null && rival.fleeing());
      if (refereed && !rival.id().equals(this.told) && handle.faunaId().compareTo(rival.id()) < 0) {
         Halter.of(handle).tellBout(rival.id(), true);
      }

      this.told = rival == null ? null : rival.id();
      this.contest
         .confront(
            rival == null ? null : rival.id(),
            rival == null ? null : knowledge.estimate(rival, age, handle.species()),
            rival == null ? 0.0F : dominanceGap(ctx, rival),
            rival == null ? 0.0F : this.exchangeDeficit(),
            rival != null && rival.provoked(),
            ctx.fighter(),
            ctx.boutAgainst(rival),
            rival != null && !housemate ? rival.relation().intensity() : 0.0F
         );
   }

   private static boolean ownerAtHand(HandoffContext ctx) {
      UUID owner = Halter.of(ctx.handle()).ownerId();
      Representation rep = owner == null ? null : ctx.knowledge().of(owner);
      return rep != null && rep.visible() && rep.lastKnownPos().distanceTo(ctx.handle().bodyPosition()) <= 32.0;
   }

   @Override
   public void debrief(HandoffContext ctx) {
      Knowledge knowledge = ctx.knowledge();
      long age = ctx.age();
      UUID lost = this.contest.takeLostSight();
      if (lost != null) {
         knowledge.noteUnreachable(lost, age);
      }
   }

   @Override
   public void collectYield(HandoffContext ctx) {
      Knowledge knowledge = ctx.knowledge();
      AnimalHandle handle = ctx.handle();
      DriveContext context = ctx.drives();
      long age = ctx.age();
      Contest.Yield yield = this.contest.takeYield();
      if (yield != null && knowledge.of(yield.rivalId()) != null) {
         knowledge.noteLostFight(yield.rivalId(), yield.fear());
      }

      if (yield != null && knowledge.of(yield.rivalId()) != null && !Knowledge.household(handle, knowledge.of(yield.rivalId()))) {
         Representation winnerRep = knowledge.of(yield.rivalId());
         Vec3 winnerCenter = winnerRep != null ? knowledge.estimate(winnerRep, age, handle.species()) : handle.bodyPosition();
         float winnerRadius = handle.species().social().territoryRadius();
         float bravery = context.trait(Trait.BRAVERY);
         long duration = (long)Mth.lerp(bravery, 168000.0F, 72000.0F);
         knowledge.faculty(Territory.class).ifPresent(t -> t.setExile(winnerCenter, winnerRadius, age + duration));
      }

      UUID beaten = this.contest.takeWon();
      if (beaten != null) {
         Halter.of(handle).wonAgainst(beaten);
         knowledge.noteWon(beaten);
         Representation rep = knowledge.of(beaten);
         if (rep != null && Knowledge.household(handle, rep) && ownerAtHand(ctx)) {
            Halter.of(handle).tellBout(beaten, false);
         }
      }

      UUID settled = this.contest.takeSettled();
      if (settled != null) {
         knowledge.noteSettledWith(settled);
      }
   }

   private static float dominanceGap(HandoffContext ctx, Representation rival) {
      AnimalHandle handle = ctx.handle();
      DriveContext context = ctx.drives();
      float ownSize = (float)(handle.bounds().getXsize() * handle.bounds().getYsize());
      float theirSize = rival.apparentSize();
      float ratio = theirSize <= 0.0F ? 1.0F : ownSize / theirSize;
      float mine = SocialTuning.dominanceScore(context.trait(Trait.DOMINANCE), ratio, context.healthFraction());
      float theirs = SocialTuning.dominanceScore(0.5F, ratio <= 0.0F ? 1.0F : 1.0F / ratio, 0.5F);
      PairSession session = PairSession.find(handle.faunaId(), rival.id());
      long seed = session == null ? handle.gameTime() : session.startedTick();
      return mine - theirs + Duel.orientedJitter(handle.faunaId(), rival.id(), seed);
   }

   private float exchangeDeficit() {
      return this.contest.engagement().frustration();
   }
}

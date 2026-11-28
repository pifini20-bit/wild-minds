package com.wildminds.liveengine.fauna.core;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.body.stats.FaunaStatSheet;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.debug.DriveAutopsy;
import com.wildminds.liveengine.fauna.debug.FaunaDebug;
import com.wildminds.liveengine.fauna.drive.BegDrive;
import com.wildminds.liveengine.fauna.drive.Drive;
import com.wildminds.liveengine.fauna.drive.PlayDrive;
import com.wildminds.liveengine.fauna.drive.SocialTuning;
import com.wildminds.liveengine.fauna.know.Larder;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.Wants;
import com.wildminds.liveengine.fauna.reservoir.Reservoirs;
import com.wildminds.liveengine.fauna.steer.Flock;
import com.wildminds.liveengine.fauna.steer.Steering;
import com.wildminds.liveengine.util.PerfClock;

public final class FaunaTicker {
   public static final List<Phase> ORDER = List.of(Phase.values());
   private static final PerfClock.Section[] PHASE_CLOCK = phaseClocks();

   static boolean inCompany(FaunaMind mind) {
      AnimalHandle handle = mind.handle();
      double ring = Flock.cohesionRadius(handle);
      Vec3 at = handle.bodyPosition();

      for (Representation rep : mind.knowledge().all()) {
         if (mind.knowledge().caresAbout(rep.id()) && mind.knowledge().estimate(rep, mind.age(), handle.species()).distanceTo(at) <= ring) {
            return true;
         }
      }

      return false;
   }

   private static UUID begging(FaunaMind mind) {
      Drive holder = mind.holder();
      if (holder != null && "beg".equals(holder.id())) {
         Larder.Offer offer = BegDrive.bestOffer(mind.context(), mind.engagedId());
         return offer != null && offer.edible() ? offer.holder() : null;
      } else {
         return null;
      }
   }

   private static UUID approaching(FaunaMind mind) {
      Drive holder = mind.holder();
      if (holder == null) {
         return null;
      } else {
         return !"beg".equals(holder.id()) && !"sniff".equals(holder.id()) ? null : mind.subjectId();
      }
   }

   private static UUID sniffing(FaunaMind mind) {
      Drive holder = mind.holder();
      return holder != null && "sniff".equals(holder.id()) ? mind.subjectId() : null;
   }

   static float playWant(FaunaMind mind) {
      boolean plays = mind.arbiter().drives().stream().anyMatch(d -> "play".equals(d.id()));
      return plays ? PlayDrive.want(mind.context()) : 0.0F;
   }

   private FaunaTicker() {
   }

   public static void tick(FaunaMind mind) {
      AnimalHandle handle = mind.handle();
      float[] stats = null;
      if (handle instanceof FaunaBase body) {
         FaunaStatSheet sheet = body.getStatSheet();
         stats = new float[]{sheet.con(), sheet.ath(), sheet.agi(), sheet.prw(), sheet.pot(), sheet.vig()};
      }

      MindSheet.enter(handle.species(), mind.temper(), stats);

      try {
         think(mind);
      } finally {
         MindSheet.exit();
      }
   }

   private static void think(FaunaMind mind) {
      AnimalHandle handle = mind.handle();
      mind.advanceAge(handle.gameTime());
      int stagger = Math.floorMod(handle.faunaId().hashCode(), 20);
      long clock = mind.age() + stagger;
      double farLine = Math.max(48.0, handle.simulationRange() * 0.5);
      double playerDistance = handle.nearestPlayerDistance(farLine + 1.0);
      boolean far = playerDistance > farLine;
      mind.setFarThink(far);
      if (FaunaDebug.paused()) {
         if (!mind.paused()) {
            mind.collapse();
         }

         mind.setPaused(true);
      } else {
         mind.setPaused(false);
         boolean wasDown = mind.downed();
         boolean isDown = handle.incapacitated();
         mind.setDowned(isDown);
         if (isDown) {
            if (!wasDown) {
               mind.collapse();
            }
         } else {
            int thinkPeriod = far ? 8 : 2;
            boolean senseNow = clock % 20L == 0L;
            boolean reservoirNow = clock % 20L == 0L;
            boolean thinkNow = clock % thinkPeriod == 0L;

            for (Phase phase : ORDER) {
               boolean run = switch (phase) {
                  case IDENTITY -> true;
                  case SENSE -> senseNow;
                  case RESERVOIR -> reservoirNow;
                  case KNOW, DRIVE, ARBITER, BEHAVIOR, MANEUVER, MOVE -> thinkNow;
                  case STEER, ACTUATE -> true;
               };
               if (run) {
                  mind.notePhase(phase);
                  long phaseStart = PHASE_CLOCK[phase.ordinal()].start();

                  try {
                     runPhase(phase, mind);
                  } finally {
                     PHASE_CLOCK[phase.ordinal()].end(phaseStart);
                  }
               }
            }
         }
      }
   }

   private static PerfClock.Section[] phaseClocks() {
      Phase[] phases = Phase.values();
      PerfClock.Section[] clocks = new PerfClock.Section[phases.length];

      for (Phase phase : phases) {
         clocks[phase.ordinal()] = PerfClock.server("fauna." + phase.name().toLowerCase(Locale.ROOT));
      }

      return clocks;
   }

   private static void runPhase(Phase phase, FaunaMind mind) {
      switch (phase) {
         case IDENTITY:
            mind.temper();
            break;
         case SENSE:
            mind.perception().scan(mind.handle());
            break;
         case RESERVOIR:
            mind.reservoirs().refresh(mind.handle(), inCompany(mind));
            mind.publishPlayful();
            break;
         case KNOW:
            know(mind);
            break;
         case DRIVE:
            mind.arbiter().score(mind.context());
            DriveAutopsy.watch(mind.handle(), mind);
            break;
         case ARBITER:
            mind.setHolder(mind.arbiter().pick(mind.context()));
            mind.publishSignals();
            break;
         case BEHAVIOR:
            mind.runBehavior();
            Gaze.tick(mind);
            break;
         case MANEUVER:
            mind.runManeuvers();
            mind.publishStalk();
            break;
         case MOVE:
            mind.route().tick(mind.handle(), mind.age());
            break;
         case STEER:
            mind.setIntent(
               Steering.steer(
                  mind.handle(),
                  mind.ring(),
                  mind.approach(),
                  mind.route().effectiveTarget(mind.handle()),
                  mind.holder() == null ? 0.0F : mind.urgency(),
                  mind.running(),
                  mind.route().distanceToEnd(mind.handle().bodyPosition()),
                  mind.threatPoints(),
                  mind.flock(),
                  mind.neighbours(),
                  mind.route().planned(),
                  mind.temper()
               )
            );
            break;
         case ACTUATE:
            mind.handle().applyMove(mind.intent());
            mind.publishSprint();
            mind.publishGlide();
            mind.publishEdges();
      }
   }

   private static void know(FaunaMind mind) {
      PairSession.closeStale(mind.handle().gameTime(), 12000L, SocialTuning.SETTLED_KEEP_TICKS);
      Reservoirs stores = mind.reservoirs();
      Drive holder = mind.holder();
      Representation warned = holder == null ? null : holder.warns(mind.context());
      mind.knowledge()
         .integrate(
            mind.handle(),
            mind.perception(),
            mind.age(),
            mind.temper(),
            mind.cornered(),
            new Wants(
               stores.level("company"),
               PlayDrive.content(mind.context()),
               holder == null ? Wants.Want.NONE : holder.shows(),
               warned == null ? null : warned.id(),
               stores.level("fatigue"),
               holder != null && holder.shows() == Wants.Want.HUNGRY ? mind.engagedId() : null,
               playWant(mind),
               PlayDrive.playsRough(mind.context()),
               begging(mind),
               mind.context().carriesGift(),
               approaching(mind),
               sniffing(mind),
               mind.armedAgainst()
            )
         );
      mind.integratePlaces();
      mind.pocket().stand(mind.handle().bodyPosition());
      if (mind.ragesAtWalls()) {
         Halter.of(mind.handle()).breakOut();
      }

      mind.publishStartle();
   }
}

package com.wildminds.worldengine;

import com.wildminds.liveengine.BidShape;
import com.wildminds.liveengine.Election;
import java.util.List;
import java.util.function.ToDoubleFunction;
import org.jspecify.annotations.Nullable;

/**
 * The drives of a world: the events it may want to happen (the Live Engine's drives, for a world), with the scoring
 * each uses. Each that is about someone elects whom (the player to whom nothing has happened longest, as a rule, and
 * keeps them unless another is twice as fit):
 * <ul>
 * <li>quiet: always, a little: what the world does when nothing else calls (nothing);</li>
 * <li>storm: the sky's pressure, once the weather is fair (the wrathful brew one sooner);</li>
 * <li>raid: tension, against a settlement with a bandit camp near it, with someone there (the wrathful send it sooner);
 * never in a peaceful world, never at a newcomer still in their grace, nor (by its mercy) at one having a hard time,
 * nor one badly hurt;</li>
 * <li>migration: wonder, by day, about someone out in the wild under the open sky (a herd passes);</li>
 * <li>star: wonder, by night, about someone under the open sky (a falling star);</li>
 * <li>harvest: bounty (built by hardship), by day, about someone in a settlement (the one who has had the hardest time
 * first; the merciful send it sooner);</li>
 * <li>caravan: trade, about someone near a finished road (the orderly send them sooner).</li>
 * </ul>
 */
public final class Drives {
   public static final String QUIET = "quiet";
   public static final String STORM = "storm";
   public static final String RAID = "raid";
   public static final String MIGRATION = "migration";
   public static final String STAR = "star";
   public static final String HARVEST = "harvest";
   public static final String CARAVAN = "caravan";
   /** The events (all but the quiet), as the settings and the command name them. */
   public static final List<String> EVENTS = List.of(STORM, RAID, MIGRATION, STAR, HARVEST, CARAVAN);
   /** What a site near a player is, for the events about one ("camp": a bandit camp's middle, "road": a road, "bell"). */
   public static final String CAMP = "camp";
   public static final String ROAD = "road";
   public static final String BELL = "bell";

   private Drives() {
   }

   /** All of them, new (each world has its own: they keep whom they are about), the order they are listed in when shown. */
   public static List<Drive> all() {
      return List.of(new Quiet(), new Storm(), new Raid(), new Migration(), new Star(), new Harvest(), new Caravan());
   }

   /** A threshold from a trait, lowered by the world's stillness (a world quiet long wants something to happen). */
   public static float threshold(WorldMind mind, Trait keen, float atKeen, float atReluctant) {
      return BidShape.threshold(mind.trait(keen), atKeen, atReluctant) * (1.0F - 0.4F * mind.reservoirs().level(Reservoirs.STILLNESS));
   }

   /** Whether, by its mercy, the world spares {@code r} its dangers (they are having a hard time, or are badly hurt). */
   public static boolean spared(WorldMind mind, Representation r) {
      return r.hardship > 0.9F - 0.6F * mind.trait(Trait.MERCY) || r.health < 0.5F;
   }

   /** How fit {@code r} is to have something happen about them: more, the longer since anything did. */
   static float due(WorldMind mind, Representation r) {
      return 0.4F + 0.6F * r.quiet(mind.now());
   }

   /** A drive about someone: it elects them as it bids. */
   abstract static class About implements Drive {
      @Nullable Representation subject;

      @Override
      public boolean needsASubject() {
         return true;
      }

      @Override
      public @Nullable Representation subject() {
         return this.subject;
      }

      @Override
      public void choose(@Nullable Representation who) {
         this.subject = who;
      }

      /** How fit each of those in the world is (0: not at all). */
      abstract double fit(WorldMind mind, Representation r);

      /** Its bid, with someone fit for it. */
      abstract float bid(WorldMind mind);

      @Override
      public float score(WorldMind mind) {
         ToDoubleFunction<Representation> fit = r -> r.present ? this.fit(mind, r) : 0.0;
         this.subject = Election.elect(this.subject, mind.knowledge().present(), fit);
         return this.subject == null ? 0.0F : this.bid(mind) * (float)Math.min(1.0, fit.applyAsDouble(this.subject));
      }
   }

   // ---- quiet

   static final class Quiet implements Drive {
      @Override
      public String id() {
         return QUIET;
      }

      @Override
      public float score(WorldMind mind) {
         return 0.08F;
      }

      @Override
      public boolean yields() {
         return true;
      }
   }

   // ---- the sky

   static final class Storm implements Drive {
      @Override
      public String id() {
         return STORM;
      }

      @Override
      public @Nullable String store() {
         return Reservoirs.PRESSURE;
      }

      @Override
      public float spends() {
         return 1.0F;
      }

      @Override
      public long rests() {
         return 6000L;
      }

      @Override
      public float score(WorldMind mind) {
         if (!mind.weatherFree || mind.knowledge().present().isEmpty()) {
            return 0.0F;
         }

         return BidShape.felt(mind.reservoirs().level(Reservoirs.PRESSURE), threshold(mind, Trait.WRATH, 0.45F, 0.8F));
      }
   }

   // ---- danger

   static final class Raid extends About {
      @Override
      public String id() {
         return RAID;
      }

      @Override
      public @Nullable String store() {
         return Reservoirs.TENSION;
      }

      @Override
      public long rests() {
         return 12000L;
      }

      @Override
      double fit(WorldMind mind, Representation r) {
         if (mind.peaceful || !r.sites.containsKey(CAMP) || r.graced(mind.trait(Trait.WRATH)) || spared(mind, r)) {
            return 0.0;
         }

         return due(mind, r);
      }

      @Override
      float bid(WorldMind mind) {
         return BidShape.felt(mind.reservoirs().level(Reservoirs.TENSION), threshold(mind, Trait.WRATH, 0.4F, 0.8F));
      }
   }

   // ---- wonders

   static final class Migration extends About {
      @Override
      public String id() {
         return MIGRATION;
      }

      @Override
      public @Nullable String store() {
         return Reservoirs.WONDER;
      }

      @Override
      public float spends() {
         return 0.6F;
      }

      @Override
      public long rests() {
         return 6000L;
      }

      @Override
      double fit(WorldMind mind, Representation r) {
         return !mind.night && r.surface && r.openSky && r.settlement == null ? due(mind, r) : 0.0;
      }

      @Override
      float bid(WorldMind mind) {
         return BidShape.felt(mind.reservoirs().level(Reservoirs.WONDER), threshold(mind, Trait.WHIMSY, 0.45F, 0.8F));
      }
   }

   static final class Star extends About {
      @Override
      public String id() {
         return STAR;
      }

      @Override
      public @Nullable String store() {
         return Reservoirs.WONDER;
      }

      @Override
      public long rests() {
         return 12000L;
      }

      @Override
      double fit(WorldMind mind, Representation r) {
         return mind.night && r.surface && r.openSky ? due(mind, r) : 0.0;
      }

      @Override
      float bid(WorldMind mind) {
         return BidShape.felt(mind.reservoirs().level(Reservoirs.WONDER), threshold(mind, Trait.WHIMSY, 0.4F, 0.75F));
      }
   }

   // ---- boons

   static final class Harvest extends About {
      @Override
      public String id() {
         return HARVEST;
      }

      @Override
      public @Nullable String store() {
         return Reservoirs.BOUNTY;
      }

      @Override
      public long rests() {
         return 12000L;
      }

      @Override
      double fit(WorldMind mind, Representation r) {
         return !mind.night && r.sites.containsKey(BELL) ? 0.5 + Math.min(1.0, r.hardship) + 0.2 * r.quiet(mind.now()) : 0.0;
      }

      @Override
      float bid(WorldMind mind) {
         return BidShape.felt(mind.reservoirs().level(Reservoirs.BOUNTY), threshold(mind, Trait.MERCY, 0.4F, 0.8F));
      }
   }

   // ---- the realm's own life

   static final class Caravan extends About {
      @Override
      public String id() {
         return CARAVAN;
      }

      @Override
      public @Nullable String store() {
         return Reservoirs.TRADE;
      }

      @Override
      public float spends() {
         return 1.0F;
      }

      @Override
      public long rests() {
         return 3600L;
      }

      @Override
      double fit(WorldMind mind, Representation r) {
         return r.sites.containsKey(ROAD) ? due(mind, r) : 0.0;
      }

      @Override
      float bid(WorldMind mind) {
         return BidShape.felt(mind.reservoirs().level(Reservoirs.TRADE), threshold(mind, Trait.ORDER, 0.35F, 0.7F));
      }
   }
}

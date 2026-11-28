package com.wildminds.liveengine.fauna.know;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.config.WorldRules;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Buck;
import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.api.Delivery;
import com.wildminds.liveengine.fauna.api.ExpressionKey;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.HeardSound;
import com.wildminds.liveengine.fauna.api.Hurt;
import com.wildminds.liveengine.fauna.api.Kind;
import com.wildminds.liveengine.fauna.api.Kindness;
import com.wildminds.liveengine.fauna.api.Ladder;
import com.wildminds.liveengine.fauna.api.MoveMode;
import com.wildminds.liveengine.fauna.api.Order;
import com.wildminds.liveengine.fauna.api.Relation;
import com.wildminds.liveengine.fauna.api.RelationType;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;
import com.wildminds.liveengine.fauna.api.TamingMatrix;
import com.wildminds.liveengine.fauna.api.Touch;
import com.wildminds.liveengine.fauna.api.Valence;
import com.wildminds.liveengine.fauna.api.Witness;
import com.wildminds.liveengine.fauna.behavior.Duel;
import com.wildminds.liveengine.fauna.core.PairSession;
import com.wildminds.liveengine.fauna.debug.MindLog;
import com.wildminds.liveengine.fauna.debug.TameLog;
import com.wildminds.liveengine.fauna.drive.BidShape;
import com.wildminds.liveengine.fauna.drive.SocialTuning;
import com.wildminds.liveengine.fauna.drive.SurvivalTuning;
import com.wildminds.liveengine.fauna.identity.Temper;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.sense.Perception;
import com.wildminds.liveengine.fauna.sense.TouchSense;

public final class Knowledge {
   final Map<UUID, Representation> known = new HashMap<>();
   private final List<Faculty> faculties;
   private final Map<Class<?>, Faculty> facultiesByType;
   private final Obedience obedience = new Obedience();
   private final Courtship courtship = new Courtship();
   private Wants wants = Wants.EAGER;
   @Nullable
   private UUID heedLast;
   @Nullable
   private UUID settled;
   private final List<ExpressionKey> moments = new ArrayList<>();
   private final ActMemory keeping = new ActMemory(CourtshipTuning.KEEP_HALF_LIFE_TICKS.i());
   private long awakeSince = Long.MIN_VALUE;
   private long urgedAt = -4611686018427387904L;
   private final Set<UUID> toldOff = new HashSet<>();
   private long surprisedAt = -4611686018427387904L;
   private boolean estranged;
   private float estrangement;
   private long lastForgave = Long.MIN_VALUE;
   @Nullable
   private Temper lastTemper;
   private long lastAlarmTick = Long.MIN_VALUE;
   private long passNow = Long.MIN_VALUE;
   private long lastHabituatedAt = Long.MIN_VALUE;
   private final PositionEstimator estimator = DriftEstimator.INSTANCE;
   private final Set<UUID> rebuffed = new HashSet<>();
   private final Pin crowdPin = new Pin();
   private final Pin wordPin = new Pin();
   @Nullable
   private AnimalHandle lastHandle;
   private final SocialBook social = new SocialBook();
   @Nullable
   private SpeciesProfile lastSpecies;
   private boolean hungry = true;
   private int edits;

   public Knowledge(List<Faculty> faculties) {
      this.faculties = List.copyOf(faculties);
      Map<Class<?>, Faculty> byType = new HashMap<>();

      for (Faculty faculty : this.faculties) {
         if (byType.put(faculty.getClass(), faculty) != null) {
            throw new IllegalArgumentException("two faculties of type " + faculty.getClass().getSimpleName());
         }
      }

      this.facultiesByType = Map.copyOf(byType);
   }

   public List<Faculty> faculties() {
      return this.faculties;
   }

   public <T extends Faculty> Optional<T> faculty(Class<T> type) {
      return Optional.ofNullable(type.cast(this.facultiesByType.get(type)));
   }

   public Knowledge() {
      this(List.of());
   }

   public Obedience obedience() {
      return this.obedience;
   }

   public Courtship courtship() {
      return this.courtship;
   }

   public boolean courting(AnimalHandle handle, @Nullable Representation rep) {
      return rep != null && rep.isPlayer() && Halter.of(handle).tameable() && Halter.of(handle).ownerId() == null;
   }

   private static Ladder acts(AnimalHandle handle) {
      return Halter.of(handle).stagePool();
   }

   public boolean holdsOff(AnimalHandle handle, @Nullable Representation rep) {
      if (this.courting(handle, rep) && acts(handle).fedBy(Delivery.PREY) != null) {
         RelationType answer = rep.relation().type();
         return answer != RelationType.IGNORES && answer != RelationType.PACK;
      } else {
         return false;
      }
   }

   private boolean answersSpar(AnimalHandle handle, Representation rep) {
      Check asked = rep.asked();
      return this.courting(handle, rep)
         && asked != null
         && asked.engages() == Check.Engagement.SPAR
         && this.courtship.playing(rep.id())
         && PairSession.find(handle.faunaId(), rep.id()) == null;
   }

   public boolean sparring(AnimalHandle handle, UUID courter) {
      if (!this.courting(handle, this.known.get(courter))) {
         return false;
      } else if (!this.courtship.playing(courter)) {
         return false;
      } else if (!acts(handle).recognises(Check.Engagement.SPAR)) {
         return false;
      } else {
         PairSession bout = PairSession.find(handle.faunaId(), courter);
         return bout != null && "spar".equals(bout.kind());
      }
   }

   public Wants wants() {
      return this.wants;
   }

   private Courtship.Pay court(AnimalHandle handle, Temper temper, Representation rep, Courtship.Act act, float units, float want, boolean asked) {
      return this.court(handle, temper, rep, act, units, want, asked, true);
   }

   private Courtship.Pay court(
      AnimalHandle handle, Temper temper, Representation rep, Courtship.Act act, float units, float want, boolean asked, boolean closes
   ) {
      if (!walledIn(handle) && !struck(rep, this.passNow)) {
         this.introduce(rep);
         Courtship.Pay pay = this.courtship.court(this.social, rep.id(), act, units, temper, this.wants, want, asked, closes);
         if (!closes) {
            return pay;
         } else {
            SocialBook.Opinion row = this.social.of(rep.id());
            TameLog.paid(speciesName(handle), handle.faunaId(), rep.id(), act.name(), row.like(), row.familiarity(), row.fear(), row.anger(), handle.gameTime());
            pay.shown(Halter.of(handle), rep.id(), this::moment);
            return pay;
         }
      } else {
         return Courtship.Pay.NOTHING;
      }
   }

   public static String speciesName(AnimalHandle handle) {
      return handle instanceof FaunaBase body ? body.speciesId() : "?";
   }

   private void introduce(Representation rep) {
      Relation species = rep.staticRelation();
      this.social.introduce(rep.id(), priorFear(species), priorAnger(species), species.type() == RelationType.RIVAL);
   }

   private static float priorFear(Relation species) {
      return species.type() == RelationType.AFRAID ? species.intensity() : 0.0F;
   }

   private static float priorAnger(Relation species) {
      return Bend.isFighting(species.type()) ? species.intensity() : 0.0F;
   }

   public Relation standing(Representation rep) {
      Relation species = rep.staticRelation();
      float fear = Math.max(0.0F, this.liveFear(rep));
      float anger = Math.max(0.0F, this.liveAnger(rep));
      float lead = Math.max(fear, anger);
      if (lead < 0.005F) {
         return species;
      } else {
         Relation held = fear >= anger
            ? new Relation(RelationType.AFRAID, fear)
            : new Relation(this.social.of(rep.id()).ritual() ? RelationType.RIVAL : RelationType.ATTACKS, anger);
         return Bend.isNegative(species.type()) && lead <= species.intensity() && held.type() == species.type() ? species : held;
      }
   }

   public float liveFear(Representation rep) {
      return Mth.clamp(this.social.of(rep.id()).fear() + rep.fearStir(), -1.0F, 1.0F);
   }

   public float liveAnger(Representation rep) {
      return Mth.clamp(this.social.of(rep.id()).anger() + rep.angerStir(), -1.0F, 1.0F);
   }

   private void jolt(Representation rep, float fear, float anger, boolean ritual, float learned) {
      float kept = Mth.clamp(learned, 0.0F, 1.0F);
      rep.stir(Math.max(0.0F, fear) * (1.0F - kept), Math.max(0.0F, anger) * (1.0F - kept));
      this.social.shaken(rep.id(), fear * kept);
      this.social.angered(rep.id(), anger * kept, ritual);
   }

   private void feelNow(Representation rep, float fear, float anger) {
      SocialBook.Opinion row = this.social.of(rep.id());
      rep.stirTo(fear - row.fear(), anger - row.anger());
   }

   private static boolean struck(Representation rep, long now) {
      return rep.hurtWithin(now, CourtshipTuning.CAREFUL_TICKS.i());
   }

   private static float trust(SocialBook.Opinion row) {
      return Math.max(0.0F, -row.fear()) * row.familiarity();
   }

   private static float forbearance(SocialBook.Opinion row) {
      return Math.max(0.0F, -row.anger());
   }

   private static boolean walledIn(AnimalHandle handle) {
      return trapped(handle) && Halter.of(handle).ownerId() == null;
   }

   private static boolean trapped(AnimalHandle handle) {
      return handle.faunaMind() != null && handle.faunaMind().pocket().trapped();
   }

   private static float fearOfPlace(AnimalHandle handle) {
      return handle.faunaMind() == null ? 0.0F : handle.faunaMind().caged();
   }

   public float fightShare(AnimalHandle handle) {
      return this.lastTemper == null ? 0.0F : this.fightShare(handle, this.lastTemper, false);
   }

   public float bondShare(AnimalHandle handle) {
      return this.ownerBond(handle);
   }

   public void letGo(UUID owner) {
      this.courtship.forget(owner);
   }

   public void freed(UUID id) {
      this.courtship.freed(this.social, id);
   }

   private float ownerBond(AnimalHandle handle) {
      UUID owner = Halter.of(handle).ownerId();
      return owner == null ? 0.0F : this.social.of(owner).bond() / 1000.0F;
   }

   private float introduced(AnimalHandle handle, UUID id) {
      return this.ownerAtHand(handle, id) ? 1.0F + this.ownerBond(handle) : 1.0F;
   }

   private boolean ownerAtHand(AnimalHandle handle, UUID id) {
      UUID owner = Halter.of(handle).ownerId();
      if (owner != null && !owner.equals(id)) {
         Representation by = this.known.get(owner);
         return by != null && by.visible() && by.lastKnownPos().distanceTo(handle.bodyPosition()) <= 16.0;
      } else {
         return false;
      }
   }

   private float ownersWord(AnimalHandle handle, Representation rep, long now) {
      float worth = this.obedience.share() * KnowTuning.OFFER_SHADE_MAX.f();
      float given = this.ownerAtHand(handle, rep.id()) ? worth : Math.min(rep.word(), worth);
      return Math.max(given, this.wordPin.level(rep.id(), now));
   }

   private static boolean guest(AnimalHandle handle, Representation rep) {
      return keeper(handle, rep) && !Halter.of(handle).ownedBy(rep.id());
   }

   public static float reserve(AnimalHandle handle, Temper temper, Representation rep) {
      return !household(handle, rep) && !guest(handle, rep) ? 0.0F : Courtship.comfort(temper);
   }

   private float householdWarmth(AnimalHandle handle, Temper temper, Representation rep) {
      boolean walking = Halter.of(handle).order() == Order.FOLLOW && rep.lastVelocity().horizontalDistance() > 0.05 && handle.velocity().horizontalDistance() > 0.05;
      return SocialBookTuning.HOUSEHOLD_LIKE_PER_PERIOD.f()
         * (1.0F - BendTuning.AGGRESSION_SLOWS_WARMTH.f() * temper.get(Trait.AGGRESSION))
         * (walking ? SocialBookTuning.WALK_WARMTH.f() : 1.0F)
         * (1.0F + this.ownerBond(handle));
   }

   public void keep(UUID id, Courtship.Act act, float units, float want) {
      if (this.lastHandle != null && this.lastTemper != null && !(units <= 0.0F)) {
         Representation hitter = this.known.get(id);
         if (hitter == null || !struck(hitter, this.lastHandle.gameTime())) {
            long now = this.lastHandle.gameTime();
            SocialBook.Opinion row = this.social.of(id);
            boolean steady = act == Courtship.Act.RIDE || act == Courtship.Act.COMPANY;
            float paid = Courtship.raw(
               act, units, this.lastTemper, steady ? 1.0F : want, steady ? 0.0F : this.keeping.had(id, act.ordinal(), now), Math.max(0.0F, row.fear())
            );
            if (!(paid <= 0.0F)) {
               paid *= this.introduced(this.lastHandle, id);
               if (!steady) {
                  this.keeping.counts(id, now)[act.ordinal()] += units;
               }

               this.social.courted(id, paid * Courtship.dim(row.like()), paid * CourtshipTuning.LIKE_FAMILIARITY.f() * Courtship.dim(row.familiarity()));
               Representation rep = this.known.get(id);
               boolean tolerated = rep != null
                  && row.like() > 0.0F
                  && (rep.relation().type() == RelationType.PACK || rep.relation().type() == RelationType.IGNORES);
               if (tolerated) {
                  this.social.bonded(id, paid * CourtshipTuning.BOND_PER_PAY.f() * row.familiarity());
               }
            }
         }
      }
   }

   private static boolean keeper(AnimalHandle handle, Representation rep) {
      return rep.isPlayer() && Halter.of(handle).ownerId() != null;
   }

   public boolean urged() {
      return this.lastHandle != null && this.lastHandle.gameTime() - this.urgedAt < KnowTuning.URGED_TICKS.i();
   }

   void noteUrged(long gameTime) {
      this.urgedAt = gameTime;
   }

   public float courage(AnimalHandle handle, Temper temper) {
      float own = Courage.of(temper, this.all(), handle.bodyPosition());
      UUID owner = Halter.of(handle).ownerId();
      Representation rep = owner == null ? null : this.known.get(owner);
      return rep != null && rep.visible() ? Courage.withBond(own, this.social.of(owner).bond() / 1000.0F) : own;
   }

   @Nullable
   public Relation answer(UUID id) {
      Representation rep = this.known.get(id);
      if (rep != null) {
         return rep.relation();
      } else {
         Relation band = this.social.band(id);
         return band != null ? band : held(this.social.remembered(id));
      }
   }

   @Nullable
   public Relation held(UUID id) {
      return held(this.social.of(id));
   }

   @Nullable
   private static Relation held(SocialBook.Opinion row) {
      float fear = Math.max(0.0F, row.fear());
      float anger = Math.max(0.0F, row.anger());
      if (Math.max(fear, anger) < 0.005F) {
         return null;
      } else {
         return fear >= anger ? new Relation(RelationType.AFRAID, fear) : new Relation(row.ritual() ? RelationType.RIVAL : RelationType.ATTACKS, anger);
      }
   }

   private float feel(AnimalHandle handle, Representation rep, boolean cornered, double keepFear, double keepAnger) {
      rep.calm(keepFear, keepAnger);
      float fear = this.liveFear(rep);
      if (cornered && fear > 0.0F && !Halter.of(handle).ownedBy(rep.id())) {
         float turned = fear * KnowTuning.CORNERED_TURN.f();
         rep.stir(-turned, turned);
      }

      return Math.min(Math.max(0.0F, this.social.of(rep.id()).anger()), priorAnger(rep.staticRelation()));
   }

   private float fightShare(AnimalHandle handle, Temper temper, boolean cornered) {
      return Bend.fightShare(this.courage(handle, temper), temper.get(Trait.AGGRESSION), cornered) * Bend.condition(handle.healthFraction());
   }

   private void pressed(AnimalHandle handle, Temper temper, Representation rep, float pressure, float anger, boolean cornered, boolean ritual, long elapsed) {
      Relation live = rep.relation();
      if (Bend.isPressable(live.type()) && elapsed > 0L) {
         SocialBook.Opinion row = this.social.of(rep.id());
         float rise = Bend.pressRise(Math.max(Math.max(0.0F, this.liveFear(rep)), anger), pressure, row.like(), elapsed)
            * (1.0F - Mth.clamp(forbearance(row), 0.0F, 1.0F));
         if (!(rise <= 0.0F)) {
            float share = this.fightShare(handle, temper, cornered);
            this.jolt(rep, rise * (1.0F - share) * KnowTuning.nerveGain(temper.get(Trait.NERVOUSNESS)), rise * share, ritual, KnowTuning.PRESS_LEARNED.f());
         }
      }
   }

   private static float startle(AnimalHandle handle, Vec3 at) {
      double gap = at.distanceTo(handle.bodyPosition()) - handle.bounds().getXsize() * 0.5;
      return Mth.clamp(1.0F - (float)(gap / KnowTuning.STARTLE_RING.f()), 0.0F, 1.0F);
   }

   private void surprised(Temper temper, AnimalHandle handle, Representation rep, float knewBefore, float closeness) {
      SocialBook.Opinion row = this.social.of(rep.id());
      if (rep.isPlayer() || Bend.isNegative(rep.staticRelation().type())) {
         boolean ownFolk = Halter.of(handle).ownedBy(rep.id()) || household(handle, rep);
         float surprise = (1.0F - Mth.clamp(knewBefore, 0.0F, 1.0F))
            * Mth.clamp(closeness, 0.0F, 1.0F)
            * (1.0F - Mth.clamp(trust(row), 0.0F, 1.0F))
            * (ownFolk ? KnowTuning.OWNED_SURPRISE.f() : 1.0F);
         if (!(surprise <= 0.0F)) {
            this.surprisedAt = handle.gameTime();
            float before = Math.max(0.0F, this.liveFear(rep));
            float fright = Math.max(0.0F, Math.min(1.0F, surprise * KnowTuning.nerveGain(temper.get(Trait.NERVOUSNESS))) - before);
            this.jolt(
               rep,
               fright,
               surprise * this.fightShare(handle, temper, false) * KnowTuning.SURPRISE_ANGER.f(),
               row.anger() > 0.0F ? row.ritual() : contested(handle, rep, rep.sameSpecies()),
               KnowTuning.SURPRISE_LEARNED.f()
            );
            if (this.courting(handle, rep)) {
               TameLog.surprised(
                  speciesName(handle), handle.faunaId(), rep.id(), knewBefore, closeness, this.liveFear(rep), this.liveAnger(rep), handle.gameTime()
               );
            }
         }
      }
   }

   public boolean startledBySurprise(long gameTime) {
      return gameTime - this.surprisedAt < 20L;
   }

   private float placed(Representation was, Vec3 seen, long now, SpeciesProfile species) {
      double misplaced = Math.min(seen.distanceTo(was.lastKnownPos()), seen.distanceTo(this.estimate(was, now, species)));
      return Mth.clamp(1.0F - (float)(misplaced / KnowTuning.STARTLE_RING.f()), 0.0F, 1.0F);
   }

   private void defended(AnimalHandle handle, Temper temper, Witness seen) {
      Representation courter = this.known.get(seen.attackerId());
      Representation victim = this.known.get(seen.victimId());
      float units = Mth.clamp(seen.severity(), 0.0F, 1.0F);
      if (courter != null && victim != null && keeper(handle, courter)) {
         if (Bend.isNegative(victim.relation().type())) {
            this.keep(courter.id(), Courtship.Act.DEFEND, units, 1.0F);
         } else if (victim.id().equals(this.wants.hunting())) {
            this.keep(courter.id(), Courtship.Act.HUNT_TOGETHER, units, 0.0F);
         }
      } else if (this.courting(handle, courter) && victim != null) {
         if (Bend.isNegative(victim.relation().type())) {
            if (acts(handle).recognises(Check.Engagement.DEFEND)) {
               this.court(handle, temper, courter, Courtship.Act.DEFEND, units, 1.0F, true);
            }
         } else if (victim.id().equals(this.wants.hunting()) && acts(handle).recognises(Check.Engagement.HUNT_TOGETHER)) {
            this.court(handle, temper, courter, Courtship.Act.HUNT_TOGETHER, units, 0.0F, false);
         }
      }
   }

   private boolean calm(Representation rep) {
      if (rep.id().equals(this.wants.fighting())) {
         return false;
      } else if (rep.id().equals(this.wants.warnedAt())) {
         return false;
      } else if (rep.manner() > CourtshipTuning.CALM_MANNER.f()) {
         return false;
      } else {
         PairSession bout = this.lastHandle == null ? null : PairSession.find(this.lastHandle.faunaId(), rep.id());
         return bout == null || !"territory_contest".equals(bout.kind());
      }
   }

   private void moment(ExpressionKey key) {
      this.moments.add(key);
   }

   public List<ExpressionKey> drainMoments() {
      if (this.moments.isEmpty()) {
         return List.of();
      } else {
         List<ExpressionKey> out = List.copyOf(this.moments);
         this.moments.clear();
         return out;
      }
   }

   public Courtship.Rite ceremony(final AnimalHandle handle) {
      return new Courtship.Rite() {
         @Override
         public void performed(UUID courter, int rung, int length) {
            Knowledge.this.moment(ExpressionKey.body(ExpressionKey.Body.COURTSHIP_RUNG));
            Halter.of(handle).tellCourter(courter, rung, length);
         }

         @Override
         public void bucked(UUID courter, int landed, int target) {
            Halter.of(handle).tellBucks(courter, landed, target);
         }

         @Override
         public void completed(UUID courter) {
            Knowledge.this.moment(ExpressionKey.body(ExpressionKey.Body.COURTSHIP_TAMED));
            Halter.of(handle).adopt(courter);
         }

         @Override
         public void asks(UUID courter, Check check) {
            Halter.of(handle).tellAsk(courter, check);
         }
      };
   }

   public void noteSnubbed(UUID id, long now) {
      this.faculty(Larder.class).ifPresent(larder -> larder.snub(id, now));
   }

   public void noteSought(@Nullable UUID id) {
      this.faculty(Larder.class).ifPresent(larder -> larder.seek(id));
   }

   public void forceOffer(UUID holder, float craving, long until) {
      this.faculty(Larder.class).ifPresent(larder -> larder.forceOffer(holder, craving, until));
   }

   public boolean estranged() {
      return this.estranged;
   }

   private void forgiveOwner(AnimalHandle handle, long now) {
      UUID owner = Halter.of(handle).ownerId();
      if (owner == null) {
         this.lastForgave = Long.MIN_VALUE;
      } else {
         long world = handle.gameTime();
         if (this.lastForgave == Long.MIN_VALUE) {
            this.lastForgave = world;
         } else {
            long elapsed = world - this.lastForgave;
            if (elapsed > 0L) {
               this.lastForgave = world;
               Representation rep = this.known.get(owner);
               if (rep != null) {
                  this.social.forgive(owner, Bend.packLine(this.standing(rep).intensity()), elapsed);
               }
            }
         }
      }
   }

   @Nullable
   public Bed bed() {
      return this.faculty(Bedding.class).map(Bedding::bed).orElse(null);
   }

   @Nullable
   public Bed searchBed(AnimalHandle handle, long now) {
      return this.faculty(Bedding.class).map(b -> b.searchBed(this.offTick(handle, now))).orElse(null);
   }

   public boolean confirmBed(AnimalHandle handle, long now) {
      return this.faculty(Bedding.class).map(b -> b.confirmBed(this.offTick(handle, now))).orElse(false);
   }

   private FacultyContext offTick(AnimalHandle handle, long now) {
      return new KnowledgePass(
         this,
         handle,
         this.lastTemper,
         now,
         handle.species(),
         List.of(),
         handle.bounds().getXsize() * 2.0,
         this.lastTemper == null
            ? 0.0F
            : Crowding.space(handle.bounds().getXsize(), this.lastTemper.get(Trait.SYMPATHY), this.lastTemper.get(Trait.NERVOUSNESS))
      );
   }

   public void integrate(AnimalHandle handle, Perception perception, long now, Temper temper, boolean cornered) {
      this.integrate(handle, perception, now, temper, cornered, Wants.EAGER);
   }

   public void integrate(AnimalHandle handle, Perception perception, long now, Temper temper, boolean cornered, Wants wants) {
      KnowledgePass pass = this.begin(handle, perception, now, temper, wants);
      this.passNow = now;
      if (this.awakeSince == Long.MIN_VALUE) {
         this.awakeSince = now;
      }

      boolean settledIn = now - this.awakeSince >= KnowTuning.SETTLE_IN_TICKS.i();
      this.sight(pass, perception, settledIn);
      this.sounds(pass, perception);
      this.blows(pass, perception, cornered, settledIn);
      this.meals(pass, perception);
      this.touches(pass, perception);
      this.bucks(pass, perception);
      this.witnesses(pass, perception);
      Vec3 position = handle.bodyPosition();
      this.search(pass, position);
      Knowledge.Tempo tempo = this.tempo(pass, cornered, position);

      for (Representation rep : this.known.values()) {
         Knowledge.Moment moment = this.approach(tempo, rep);
         this.pressing(tempo, rep, moment);
         Relation underlying = this.respond(tempo, rep, moment);
         this.loudness(tempo, rep, moment);
         this.pay(tempo, rep, moment, underlying);
      }

      this.surroundings(pass);
      this.remember(pass);
   }

   private KnowledgePass begin(AnimalHandle handle, Perception perception, long now, Temper temper, Wants wants) {
      this.wants = wants;
      this.edits++;
      this.social.voice(MindLog.on() ? (id, what) -> MindLog.event(speciesName(handle), handle.faunaId(), id, what, handle.gameTime()) : null);
      UUID heeding = wants.warnedAt() != null ? wants.warnedAt() : wants.sniffing();
      this.settled = this.heedLast != null && !this.heedLast.equals(heeding) ? this.heedLast : null;
      this.heedLast = heeding;
      if (this.settled != null) {
         MindLog.event(speciesName(handle), handle.faunaId(), this.settled, "HEED settled", handle.gameTime());
      }

      SpeciesProfile species = handle.species();
      this.hungry = handle.hungerLevel() >= SurvivalTuning.preyLine(temper.get(Trait.AGGRESSION));

      for (Representation rep : this.known.values()) {
         rep.hungry(this.hungry);
      }

      this.lastSpecies = species;
      this.lastHandle = handle;
      this.lastTemper = temper;
      this.courtship.age(now);
      double reach = handle.bounds().getXsize() * 2.0;
      float space = Crowding.space(handle.bounds().getXsize(), temper.get(Trait.SYMPATHY), temper.get(Trait.NERVOUSNESS));
      return new KnowledgePass(this, handle, temper, now, species, perception.items(), reach, space);
   }

   private void sight(KnowledgePass pass, Perception perception, boolean settledIn) {
      AnimalHandle handle = pass.handle;
      long now = pass.now;
      Temper temper = pass.temper;
      SpeciesProfile species = pass.species;
      if (Halter.of(handle).carrying()) {
         for (Representation rep : this.known.values()) {
            if (Halter.of(handle).riddenBy(rep.id())) {
               rep.felt(handle.bodyPosition(), now);
            }
         }
      }

      Set<UUID> seenNow = new HashSet<>();

      for (Perception.Seen seen : perception.visible()) {
         Representation was = this.known.get(seen.body().id());
         boolean sprung = settledIn && (was == null || !was.visible());
         float knew = was == null ? 0.0F : Math.max(was.find(now), this.placed(was, seen.body().position(), now, species));
         Representation repx = this.known
            .computeIfAbsent(
               seen.body().id(),
               id -> this.meet(id, seen.body().typeKey(), seen.body().kind().sameSpecies(), species.relationTo(seen.body().kind()), seen.body().position(), now)
            );
         repx.sighted(
            seen.body().position(),
            now,
            seen.score(),
            seen.body().visualSize(),
            seen.body().startled(),
            perception.scanSerial(),
            seen.body().heldMenace(),
            seen.body().armorFraction(),
            seen.body().sneaking(),
            seen.body().owned(),
            seen.body().leashHolder(),
            seen.body().tethered(),
            seen.body().providedBy(),
            seen.body().inWater(),
            seen.body().width(),
            seen.body().height(),
            seen.body().playful(),
            seen.body().leads(),
            seen.body().answers(),
            seen.body().pressing()
         );
         repx.seenFleeing(seen.body().fleeing());
         if (sprung) {
            this.surprised(temper, handle, repx, knew, startle(handle, seen.body().position()) * (1.0F - Mth.clamp(repx.word(), 0.0F, 1.0F)));
         }

         seenNow.add(repx.id());
      }

      for (Representation repx : this.known.values()) {
         if (!seenNow.contains(repx.id())) {
            repx.lostSight();
         }
      }
   }

   private void sounds(KnowledgePass pass, Perception perception) {
      AnimalHandle handle = pass.handle;
      SpeciesProfile species = pass.species;

      for (HeardSound sound : perception.drainSounds()) {
         pass.stimuli.add(sound);
         Representation rep = sound.sourceId() == null ? null : this.known.get(sound.sourceId());
         if (rep == null && sound.announces()) {
            rep = this.known
               .computeIfAbsent(
                  sound.sourceId(),
                  id -> this.meet(id, sound.source().typeKey(), sound.sameSpecies(), species.relationTo(sound.source()), sound.position(), sound.tick())
               );
         }

         if (rep != null) {
            rep.heard(sound.position(), sound.tick(), perception.strengthOf(handle, sound));
            if (handle.faunaId().equals(sound.about())) {
               rep.roaredAt(sound.tick(), perception.strengthOf(handle, sound));
            }
         } else {
            pass.mysteries.add(sound);
         }
      }

      pass.stimuli.addAll(perception.drainPosted());

      for (Faculty faculty : this.faculties) {
         faculty.integrate(pass);
      }
   }

   private void blows(KnowledgePass pass, Perception perception, boolean cornered, boolean settledIn) {
      AnimalHandle handle = pass.handle;
      long now = pass.now;
      Temper temper = pass.temper;
      SpeciesProfile species = pass.species;

      for (Hurt hurt : perception.drainHurts()) {
         if (!hurt.hasAttacker()) {
            this.faculty(Places.class).ifPresent(places -> places.mark(hurt.position(), TouchSense.severity(hurt, handle.maxHealth()), now));
         } else if (!hurt.attackerId().equals(handle.faunaId())) {
            Representation struck = this.known.get(hurt.attackerId());
            boolean unseen = struck == null || !struck.visible();
            float knew = struck == null ? 0.0F : struck.find(now);
            Representation rep = this.known
               .computeIfAbsent(
                  hurt.attackerId(),
                  id -> this.meet(id, hurt.kind().typeKey(), hurt.kind().sameSpecies(), species.relationTo(hurt.kind()), hurt.position(), hurt.tick())
               );
            if (this.answersSpar(handle, rep)) {
               PairSession.open(handle.faunaId(), rep.id(), "spar", handle.gameTime());
            }

            if (this.sparring(handle, hurt.attackerId())) {
               boolean won = this.courtship.sparred(rep.id(), Courtship.sparTarget(temper));
               if (won) {
                  this.court(handle, temper, rep, Courtship.Act.SPAR, 1.0F, this.wants.content(), Courtship.asksToPlay(this.wants.content(), temper));
                  PairSession.close(handle.faunaId(), rep.id());
               }

               this.moment(ExpressionKey.body(won ? ExpressionKey.Body.PLAY_WON : ExpressionKey.Body.PLAY_CAUGHT));
            } else {
               float wound = TouchSense.severity(hurt, handle.maxHealth());
               float kept = hurt.meantFor(handle.faunaId()) ? 1.0F : this.strayKept(rep, hurt.markId());
               if (kept < 1.0F) {
                  this.faculty(Places.class).ifPresent(places -> places.mark(handle.bodyPosition(), wound, now));
               }

               if (!(kept <= 0.0F)) {
                  float severity = wound * kept;
                  rep.hurtBy(hurt.position(), hurt.tick(), severity);
                  if (kept >= 1.0F) {
                     PairSession.breakTruce(handle.faunaId(), hurt.attackerId(), "territory_contest", handle.gameTime() - (now - hurt.tick()));
                  }

                  this.noteReachable(hurt.attackerId());
                  if (unseen && settledIn) {
                     this.surprised(temper, handle, rep, knew, kept);
                  }

                  float share = this.fightShare(handle, temper, cornered);
                  float turned = Math.max(0.0F, this.liveFear(rep)) * share * kept;
                  rep.stir(-turned, turned);
                  boolean housemateBout = kept >= 1.0F
                     && household(handle, rep)
                     && (disputing(handle, rep) || this.peckingOrderHolds(hurt.attackerId(), handle.gameTime()));
                  this.jolt(
                     rep,
                     Bend.woundFear(severity, share, handle.healthFraction(), KnowTuning.nerveGain(temper.get(Trait.NERVOUSNESS))),
                     severity * share,
                     contested(handle, rep, hurt.kind().sameSpecies()),
                     housemateBout ? 0.0F : KnowTuning.BLOW_LEARNED.f()
                  );
                  if (housemateBout) {
                     this.yieldBout(handle, temper, rep);
                  } else {
                     this.social
                        .betrayed(
                           hurt.attackerId(),
                           kept
                              * Math.max(
                                 this.courting(handle, rep) ? CourtshipTuning.BLOW_LIKE.f() : 0.0F,
                                 SocialBookTuning.betrayalCost(hurt.amount(), handle.maxHealth())
                              )
                        );
                  }
               }
            }
         }
      }
   }

   private void meals(KnowledgePass pass, Perception perception) {
      AnimalHandle handle = pass.handle;
      Temper temper = pass.temper;
      SpeciesProfile species = pass.species;

      for (Kindness kindness : perception.drainKindnesses()) {
         Representation rep = this.known
            .computeIfAbsent(
               kindness.sourceId(),
               id -> this.meet(
                  id, kindness.kind().typeKey(), kindness.kind().sameSpecies(), species.relationTo(kindness.kind()), kindness.position(), kindness.tick()
               )
            );
         float share = Math.max(0.0F, kindness.share());
         boolean courted = this.courting(handle, rep);
         boolean gift = kindness.delivery() == Delivery.GIFT;
         Ladder.StageDef given = gift ? acts(handle).stageOf(Check.Engagement.GIFT) : null;
         Check act = !courted ? null : (gift ? (given == null ? null : given.check()) : acts(handle).fedBy(kindness.delivery()));
         if (courted && act == null) {
            rep.fedBy(kindness.tick());
         } else {
            if (courted) {
               boolean prey = kindness.delivery() == Delivery.PREY;
               float want = Courtship.beg(prey ? Courtship.preyCraving(Halter.of(handle).tamingMatrix()) : kindness.craving(), handle.hungerLevel());
               this.court(
                  handle,
                  temper,
                  rep,
                  gift ? Courtship.Act.GIFT : (prey ? Courtship.Act.PREY : Courtship.Act.MEAL),
                  share * (!gift && !prey ? Math.max(0.0F, kindness.relish()) : 1.0F),
                  want,
                  Courtship.asked(want)
               );
               if (!gift && !prey && this.courtship.sated(rep.id(), Courtship.Act.MEAL)) {
                  Halter.of(handle).tellSated(rep.id());
               }
            } else if (keeper(handle, rep) && !guest(handle, rep)) {
               boolean prey = kindness.delivery() == Delivery.PREY;
               this.keep(
                  rep.id(),
                  gift ? Courtship.Act.GIFT : (prey ? Courtship.Act.PREY : Courtship.Act.MEAL),
                  share,
                  Courtship.beg(kindness.craving(), handle.hungerLevel())
               );
            } else {
               float by = guest(handle, rep) ? this.introduced(handle, rep.id()) : 1.0F;
               if (!struck(rep, pass.now)) {
                  this.social.fed(kindness.sourceId(), SocialBookTuning.KINDNESS_LIKE.f() * share * by, SocialBookTuning.KINDNESS_FEAR_SHARE.f());
               }
            }

            rep.fedBy(kindness.tick());
            if (Halter.of(handle).ownedBy(kindness.sourceId())) {
               this.warmToTamesInSight(handle, temper, rep, share);
            }
         }
      }
   }

   private void touches(KnowledgePass pass, Perception perception) {
      AnimalHandle handle = pass.handle;
      Temper temper = pass.temper;
      SpeciesProfile species = pass.species;

      for (Touch touch : perception.drainTouches()) {
         Representation rep = this.known
            .computeIfAbsent(
               touch.sourceId(),
               id -> this.meet(id, touch.kind().typeKey(), touch.kind().sameSpecies(), species.relationTo(touch.kind()), touch.position(), touch.tick())
            );
         TamingMatrix matrix = Halter.of(handle).tamingMatrix();
         boolean courted = this.courting(handle, rep);
         PairSession bout = PairSession.find(handle.faunaId(), touch.sourceId());
         boolean playing = bout != null && "play".equals(bout.kind());
         Ladder.StageDef hand = (!courted || !this.courtship.playing(touch.sourceId())) && !keeper(handle, rep)
            ? null
            : acts(handle).stageOf(Check.Engagement.TOUCH);
         Valence groom = matrix.act("groom");
         boolean firstDue = courted && Courtship.handOut(hand) && !this.courtship.touched(touch.sourceId());

         Courtship.TouchFace face = switch (touch.hand()) {
            case STROKE -> courted && !this.courtship.touched(touch.sourceId())
               ? Courtship.TouchFace.DECLINE
               : Courtship.petFace(groom, rep.relation().type() == RelationType.PACK);
            case HELD_OUT -> this.courtship.touched(touch.sourceId())
               ? Courtship.TouchFace.HOLDING
               : Courtship.faceOf(groom, hand, touch.fits(), touch.heldTicks(), false);
            case CLICK -> Courtship.faceOf(groom, hand, touch.fits(), touch.heldTicks(), playing);
         };
         if (touch.hand() == Touch.Hand.CLICK && firstDue && face == Courtship.TouchFace.CHECK) {
            face = Courtship.TouchFace.HOLDING;
         }

         if (touch.hand() == Touch.Hand.STROKE && face == Courtship.TouchFace.CHECK && keeper(handle, rep)) {
            this.moment(ExpressionKey.body(ExpressionKey.Body.TOUCH_ACCEPT));
         }

         switch (face) {
            case INTRUSION:
               float pressure = Manner.spiked(rep.attribution(), CourtshipTuning.TOUCH_PRESS.f());
               rep.updatePressure(pressure);
               this.moment(ExpressionKey.body(ExpressionKey.Body.TOUCH_REBUFF));
               continue;
            case DECLINE:
               this.moment(ExpressionKey.body(ExpressionKey.Body.TOUCH_DECLINE));
            case HOLDING:
            default:
               continue;
            case CHECK:
               if (keeper(handle, rep)) {
                  this.keep(rep.id(), Courtship.Act.TOUCH, 1.0F, this.wants.company());
               } else {
                  this.court(handle, temper, rep, Courtship.Act.TOUCH, 1.0F, this.wants.company(), Courtship.asked(this.wants.company()));
               }

               if (courted && touch.hand() != Touch.Hand.STROKE) {
                  this.courtship.touch(rep.id());
               }
               continue;
            case CATCH:
         }

         boolean tag = courted && this.courtship.playing(touch.sourceId()) && acts(handle).recognises(Check.Engagement.TAG);
         boolean won = tag && this.courtship.caught(touch.sourceId(), Courtship.catchTarget(temper));
         if (won) {
            this.court(handle, temper, rep, Courtship.Act.TAG, 1.0F, this.wants.content(), Courtship.asksToPlay(this.wants.content(), temper));
         }

         this.moment(ExpressionKey.body(won ? ExpressionKey.Body.PLAY_WON : ExpressionKey.Body.PLAY_CAUGHT));
      }
   }

   private void bucks(KnowledgePass pass, Perception perception) {
      AnimalHandle handle = pass.handle;
      Temper temper = pass.temper;
      boolean rideable = Halter.of(handle).rideable();

      for (Buck buck : perception.drainBucks()) {
         if (!this.courtship.atMount(buck.riderId(), rideable)) {
            if (!buck.survived() && Halter.of(handle).ownerId() != null && !Halter.of(handle).ownedBy(buck.riderId())) {
               this.moment(ExpressionKey.body(ExpressionKey.Body.MOUNT_THROWN));
               Halter.of(handle).throwRider();
            }
         } else if (buck.survived()) {
            this.courtship.bucked(buck.riderId(), Courtship.buckTarget(temper), rideable, this.ceremony(handle));
         } else {
            this.moment(ExpressionKey.body(ExpressionKey.Body.MOUNT_THROWN));
            Halter.of(handle).throwRider();
         }
      }
   }

   private void witnesses(KnowledgePass pass, Perception perception) {
      AnimalHandle handle = pass.handle;
      Temper temper = pass.temper;
      SpeciesProfile species = pass.species;

      for (Witness seen : perception.drainWitnesses()) {
         if (seen.hasAttacker() && !seen.attackerId().equals(handle.faunaId()) && !seen.attackerId().equals(seen.victimId())) {
            this.defended(handle, temper, seen);
            Representation victim = this.known.get(seen.victimId());
            Representation striker = this.known.get(seen.attackerId());
            if (striker != null && victim != null && Bend.isNegative(victim.relation().type())) {
               striker.sawDefend();
               if (household(handle, striker)) {
                  this.social
                     .warm(
                        striker.id(),
                        SocialBookTuning.KINDNESS_LIKE.f() * Mth.clamp(seen.severity(), 0.0F, 1.0F),
                        Bend.packLine(this.standing(striker), Courtship.comfort(temper))
                     );
                  this.social.habituate(striker.id());
               }
            }

            this.takeSide(handle, seen, victim);
            PairSession fight = PairSession.find(seen.victimId(), seen.attackerId());
            if (this.caresAbout(seen.victimId()) && (fight == null || !"spar".equals(fight.kind()))) {
               Representation rep = this.known
                  .computeIfAbsent(
                     seen.attackerId(),
                     id -> this.meet(
                        id,
                        seen.attackerKind().typeKey(),
                        seen.attackerKind().sameSpecies(),
                        species.relationTo(seen.attackerKind()),
                        seen.position(),
                        seen.tick()
                     )
                  );
               if (!seen.meant()) {
                  this.jolt(
                     rep,
                     0.0F,
                     seen.severity() * this.strayKept(rep, seen.markId()),
                     contested(handle, rep, seen.attackerKind().sameSpecies()),
                     KnowTuning.WITNESS_LEARNED.f()
                  );
               } else {
                  Relation defended = Bend.defendingFriend(rep.relation(), seen.severity(), seen.attackerKind().sameSpecies());
                  this.bend(rep, defended);
                  if (Bend.isFighting(defended.type())) {
                     this.social.angered(rep.id(), defended.intensity() * KnowTuning.WITNESS_LEARNED.f(), defended.type() == RelationType.RIVAL);
                  }
               }
            }
         }
      }

      Urges.integrate(this, handle, perception);
   }

   private void search(KnowledgePass pass, Vec3 position) {
      long now = pass.now;
      SpeciesProfile species = pass.species;
      AnimalHandle handle = pass.handle;
      double reach = pass.reach;

      for (Representation rep : this.known.values()) {
         if (rep.visible()) {
            rep.stopSearching();
            if (rep.lastKnownPos().distanceToSqr(position) <= reach * reach) {
               rep.canReach();
            }
         } else if (!rep.lost()) {
            if (rep.age(now) < 80L) {
               rep.stopSearching();
            } else {
               Vec3 believed = this.estimate(rep, now, species);
               if (!(believed.distanceTo(position) > 3.0) && handle.clearSightTo(believed.add(0.0, rep.height() * 0.5, 0.0))) {
                  rep.searching(now);
                  if (rep.searchedFor(now) >= Math.round(150.0F * pass.temper.get(Trait.BRAVERY))) {
                     rep.searchFailed();
                  }
               } else {
                  rep.stopSearching();
               }
            }
         }
      }
   }

   private Knowledge.Tempo tempo(KnowledgePass pass, boolean cornered, Vec3 position) {
      AnimalHandle handle = pass.handle;
      long now = pass.now;
      Temper temper = pass.temper;
      long elapsed = this.lastAlarmTick == Long.MIN_VALUE ? 1L : Math.max(0L, now - this.lastAlarmTick);
      this.lastAlarmTick = now;
      boolean habituateDue = this.lastHabituatedAt == Long.MIN_VALUE || now - this.lastHabituatedAt >= SocialBookTuning.HABITUATE_PERIOD_TICKS.l();
      if (habituateDue) {
         this.lastHabituatedAt = now;
      }

      float sightRadius = handle.senses().sightRadius();
      double retention = KnowTuning.alarmRetentionPerTick(temper.get(Trait.NERVOUSNESS));
      double fearRetention = Math.pow(retention, Courage.calm(Courage.lift(temper.get(Trait.SYMPATHY), Courage.kinNear(this.all(), handle.bodyPosition()))));
      double angerRetention = KnowTuning.angerRetentionPerTick(temper.get(Trait.AGGRESSION));
      double pressRetention = MannerTuning.pressRetentionPerTick(temper.get(Trait.NERVOUSNESS));
      boolean quarry = this.known
         .values()
         .stream()
         .anyMatch(r -> r.visible() && r.relation().type() == RelationType.EATS && r.leashHolder() == null && !r.tethered());
      float caged = fearOfPlace(handle);
      float calmed = Halter.of(handle).ownerId() == null ? 1.0F : 1.0F - this.ownerBond(handle);
      return new Knowledge.Tempo(
         pass, cornered, position, sightRadius, elapsed, habituateDue, retention, fearRetention, angerRetention, pressRetention, quarry, caged, calmed
      );
   }

   private Knowledge.Moment approach(Knowledge.Tempo tempo, Representation rep) {
      KnowledgePass pass = tempo.pass();
      AnimalHandle handle = pass.handle;
      long now = pass.now;
      Temper temper = pass.temper;
      SpeciesProfile species = pass.species;
      double reach = pass.reach;
      float space = pass.space;
      Vec3 position = tempo.position();
      float sightRadius = tempo.sightRadius();
      long elapsed = tempo.elapsed();
      double pressRetention = tempo.pressRetention();
      if (rep.visible()) {
         this.social.saw(rep.id(), now);
      }

      Vec3 believed = this.estimate(rep, now, species);
      double gap = believed.distanceTo(position);
      boolean ridden = Halter.of(handle).riddenBy(rep.id());
      boolean led = rep.leashHolder() != null || rep.tethered() || ridden;
      float rate = rep.visible() && !led ? Manner.closingRate(believed, rep.lastVelocity(), position) : 0.0F;
      float approach = Manner.closing(rate);
      float retreat = Manner.opening(rate);
      float armed = rep.armament() * (1.0F - rep.defending());
      float carriage = Manner.carriage(armed, rep.armorFraction());
      float pressure = Manner.advance(
         rep.attribution(),
         approach,
         retreat,
         rep.id().equals(this.wants.approaching()) ? 0.0F : Crowding.within(gap, space),
         Manner.hold(this.courting(handle, rep) ? 0.0F : Manner.occupancy(gap, reach), carriage),
         pressRetention,
         elapsed
      );
      float rising = pressure - rep.attribution();
      rep.updatePressure(pressure);
      boolean closing = rising > 0.0F || approach > 0.0F;
      boolean warned = rep.id().equals(this.wants.warnedAt());
      float respect = (float)Crowding.solicitStandoff(
         space,
         sightRadius,
         Crowding.guardedness(temper.get(Trait.SYMPATHY), temper.get(Trait.NERVOUSNESS)),
         Crowding.trust(this.social.of(rep.id()).fear(), this.social.of(rep.id()).familiarity(), rep.alarm())
      );
      rep.noteLine(gap, respect, Crowding.band(handle.bounds().getXsize()), closing, rep.manner() > CourtshipTuning.CALM_MANNER.f());
      boolean careful = rep.visible() && rep.manner() <= CourtshipTuning.CALM_MANNER.f() && (!closing || rep.sneakingSeen() && gap >= respect);
      if (!this.courting(handle, rep) || !careful || !closing && !warned) {
         if (this.courting(handle, rep) && closing && warned) {
            this.social.courted(rep.id(), -Math.max(0.0F, rising) * CourtshipTuning.PUSH_LIKE.f() * (1.0F - rep.offering()), 0.0F);
            this.heedLast = null;
         } else if (this.courting(handle, rep)
            && rep.id().equals(this.settled)
            && rising <= 0.0F
            && approach <= 0.0F
            && rep.visible()
            && this.wants.want() != Wants.Want.THREATENED
            && acts(handle).recognises(Check.Engagement.APPROACH)) {
            this.court(handle, temper, rep, Courtship.Act.HEED, 1.0F, 1.0F, true);
         }
      } else if (this.courtship.approached(rep.id(), elapsed) && acts(handle).recognises(Check.Engagement.APPROACH)) {
         float nerve = temper.get(Trait.NERVOUSNESS);
         this.court(handle, temper, rep, Courtship.Act.HEED, Math.max(closing ? 1.0F - nerve : nerve, CourtshipTuning.HEED_FLOOR.f()), 1.0F, true);
      }

      rep.updateCrowding(Math.max(Crowding.press(gap, space, rep.manner(), rep.find(now)), this.crowdPin.level(rep.id(), now)));
      rep.updateOffering(this.offering(rep, Halter.of(handle).tamingMatrix(), species, handle.hungerLevel()));
      return new Knowledge.Moment(gap, closing, retreat, warned, careful, respect);
   }

   private void pressing(Knowledge.Tempo tempo, Representation rep, Knowledge.Moment moment) {
      KnowledgePass pass = tempo.pass();
      AnimalHandle handle = pass.handle;
      long now = pass.now;
      Temper temper = pass.temper;
      float space = pass.space;
      boolean cornered = tempo.cornered();
      long elapsed = tempo.elapsed();
      float caged = tempo.caged();
      float calmed = tempo.calmed();
      double gap = moment.gap();
      boolean closing = moment.closing();
      boolean warned = moment.warned();
      boolean careful = moment.careful();
      float respect = moment.respect();
      if (!Halter.of(handle).ownedBy(rep.id())) {
         boolean pushing = warned && closing && !careful;
         boolean lingering = warned && !closing && rep.pressedIn();
         boolean challenged = rep.challengedWithin(now);
         if (pushing || lingering || challenged) {
            float through = pushing ? Crowding.within(gap, rep.sneakingSeen() ? respect : space) : (lingering ? rep.crowding() : 0.0F);
            float press = Math.max(Manner.pressureFactor(rep.manner()), through) * (1.0F - rep.offering());
            press *= 1.0F - Mth.clamp(rep.word(), 0.0F, 1.0F);
            this.pressed(
               handle,
               temper,
               rep,
               press,
               !pushing && !lingering ? Math.max(0.0F, this.liveAnger(rep)) : rep.heat(),
               cornered,
               rep.sameSpecies() || challenged,
               elapsed
            );
         }
      }

      if (this.rebuffed.contains(rep.id()) && rep.sameSpecies() && !Halter.of(handle).ownedBy(rep.id())) {
         this.pressed(handle, temper, rep, rep.crowding(), Math.max(0.0F, this.liveAnger(rep)), cornered, true, elapsed);
      }

      if (trapped(handle) && rep.visible()) {
         float stranger = 1.0F - Mth.clamp(this.goodwill(rep), 0.0F, 1.0F);
         this.pressed(handle, temper, rep, caged * stranger * calmed, Math.max(0.0F, this.liveAnger(rep)), cornered, false, elapsed);
         this.social.soured(rep.id(), 8.333333E-5F * calmed * stranger * (float)elapsed);
         if (rep.isPlayer() && walledIn(handle)) {
            Halter.of(handle).tellTrapped(rep.id());
         }
      }
   }

   private Relation respond(Knowledge.Tempo tempo, Representation rep, Knowledge.Moment moment) {
      KnowledgePass pass = tempo.pass();
      AnimalHandle handle = pass.handle;
      Temper temper = pass.temper;
      boolean cornered = tempo.cornered();
      long elapsed = tempo.elapsed();
      double fearRetention = tempo.fearRetention();
      double angerRetention = tempo.angerRetention();
      boolean quarry = tempo.quarry();
      double gap = moment.gap();
      boolean closing = moment.closing();
      float retreat = moment.retreat();
      boolean warned = moment.warned();
      float respect = moment.respect();
      float restingAnger = this.feel(handle, rep, cornered, Math.pow(fearRetention, elapsed), Math.pow(angerRetention, elapsed));
      Relation underlying = this.standing(rep);
      RelationType answered = rep.relation().type();
      boolean rowHolds = !underlying.equals(rep.staticRelation());
      boolean wasPack = rep.relation().type() == RelationType.PACK;
      if (Bend.isNegative(rep.relation().type())) {
         rep.bendTo(underlying);
      }

      Relation worn = Bend.toyedWith(
         underlying,
         Bend.projection(underlying, rep.relation(), this.social.of(rep.id()).like(), reserve(handle, temper, rep)),
         this.wants,
         handle.hungerLevel()
      );
      this.wear(rep, rep.isPlayer() && handle.peacefulWorld() ? Bend.peaceful(worn) : worn);
      this.social.holdBand(rep.id(), worn);
      SocialBook.Opinion row = this.social.of(rep.id());
      if (rep.relation().type() != answered && this.courting(handle, rep)) {
         TameLog.turned(
            speciesName(handle),
            handle.faunaId(),
            rep.id(),
            answered.name(),
            rep.relation().type().name(),
            row.like(),
            this.liveFear(rep),
            this.liveAnger(rep),
            rep.manner(),
            handle.gameTime()
         );
      }

      boolean hostile = Bend.isNegative(rep.relation().type());
      boolean peacefulPerson = rep.isPlayer() && handle.peacefulWorld();
      float fear = Math.max(0.0F, this.liveFear(rep));
      float anger = Math.max(0.0F, this.liveAnger(rep));
      if (hostile) {
         rep.bendTo(new Relation(rep.relation().type(), Math.max(fear, anger)));
      }

      rep.feel(
         hostile ? (peacefulPerson ? Math.max(fear, anger) : fear) : 0.0F,
         hostile && !peacefulPerson ? anger : 0.0F,
         row.ritual(),
         Math.max(this.liveAnger(rep) - restingAnger, 0.0F)
      );
      if (!rowHolds) {
         rep.quiet(Bend.unanswered(rep.relation(), rep.answers(), rep.pressing(), WorldRules.strangerShare()));
      }

      if (this.courting(handle, rep)
         && this.courtship.tolerated(rep.id(), Bend.tolerates(underlying, this.social.of(rep.id()).like()))
         && (rep.relation().type() == RelationType.UNCOMFORTABLE || rep.relation().type() == RelationType.IGNORES)) {
         this.moment(ExpressionKey.body(ExpressionKey.Body.COURTSHIP_RUNG));
         Halter.of(handle).tellCourter(rep.id(), 0, Courtship.length(Halter.of(handle).rideable()));
      }

      if (!wasPack && rep.relation().type() == RelationType.PACK) {
         PairSession.noteSettled(handle.faunaId(), rep.id(), "play", handle.gameTime());
      }

      boolean wooed = this.courting(handle, rep);
      if (wooed) {
         this.courtship
            .observe(
               rep.id(),
               rep.relation().type() == RelationType.PACK,
               this.social.of(rep.id()).familiarity(),
               Courtship.familiarityLine(temper),
               Halter.of(handle).rideable(),
               this.ceremony(handle)
            );
      }

      rep.ask(
         wooed
            ? this.courtship
               .guide(
                  rep.id(),
                  acts(handle),
                  this.wants,
                  handle.hungerLevel(),
                  warned && Bend.isNegative(underlying.type()) ? underlying.intensity() : 0.0F,
                  temper,
                  Halter.of(handle).rideable(),
                  rep.visible() && gap <= 32.0,
                  this.ceremony(handle),
                  quarry,
                  this.holdsOff(handle, rep)
               )
            : null
      );
      if (rep.isPlayer() && MindLog.on()) {
         SocialBook.Opinion seen = this.social.of(rep.id());
         MindLog.standing(
            speciesName(handle),
            handle.faunaId(),
            rep.id(),
            rep.relation().type()
               + (warned ? " warned" : "")
               + (rep.tooClose() ? " close" : "")
               + (rep.pressedIn() ? " in" : "")
               + (rep.atLine() ? " line" : "")
               + (closing ? " closing" : (retreat > 0.0F ? " opening" : " still"))
               + " ask="
               + (rep.asked() == null ? "-" : rep.asked().id())
               + " want="
               + this.wants.want(),
            String.format(
               "gap=%.1f line=%.1f manner=%.2f press=%.2f crowd=%.2f fear=%.2f anger=%.2f heat=%.2f like=%.2f fam=%.2f alarm=%.2f word=%.2f",
               gap,
               respect,
               rep.manner(),
               rep.attribution(),
               rep.crowding(),
               this.liveFear(rep),
               this.liveAnger(rep),
               rep.heat(),
               seen.like(),
               seen.familiarity(),
               rep.alarm(),
               rep.word()
            ),
            handle.gameTime()
         );
      }

      return underlying;
   }

   private void loudness(Knowledge.Tempo tempo, Representation rep, Knowledge.Moment moment) {
      KnowledgePass pass = tempo.pass();
      AnimalHandle handle = pass.handle;
      long now = pass.now;
      Temper temper = pass.temper;
      float sightRadius = tempo.sightRadius();
      long elapsed = tempo.elapsed();
      double retention = tempo.retention();
      double fearRetention = tempo.fearRetention();
      double gap = moment.gap();
      float word = rep.isPlayer()
         ? Math.max(
            this.ownersWord(handle, rep, now),
            Vouch.forPerson(
               this.estimate(rep, now, handle.species()), this.known.values(), r -> this.estimate(r, now, handle.species()), temper.get(Trait.SYMPATHY)
            )
         )
         : 0.0F;
      rep.noteOwnersWord(word);
      float spike = Alarm.spike(
         rep.relation().type(), rep.relation().intensity(), rep.find(now), gap, sightRadius, rep.manner(), Vouch.shade(rep.offering(), word)
      );
      rep.updateAlarm(spike, elapsed, fearRetention);
      rep.coolDefending(elapsed, retention);
      rep.updatePresence(rep.find(now), elapsed, retention);
   }

   private void pay(Knowledge.Tempo tempo, Representation rep, Knowledge.Moment moment, Relation underlying) {
      KnowledgePass pass = tempo.pass();
      AnimalHandle handle = pass.handle;
      Temper temper = pass.temper;
      long elapsed = tempo.elapsed();
      boolean habituateDue = tempo.habituateDue();
      double gap = moment.gap();
      boolean company = this.courting(handle, rep) && this.calm(rep) && !walledIn(handle) && !struck(rep, pass.now) && (rep.visible() || gap <= 16.0);
      if (company) {
         this.introduce(rep);
         SocialBook.Opinion opinion = this.social.of(rep.id());
         Courtship.Pay pay = Courtship.company(
            (float)elapsed / 1200.0F,
            this.wants.want() == Wants.Want.RESTLESS && gap <= 16.0,
            temper,
            Math.max(0.0F, opinion.fear()),
            opinion,
            Bend.packLine(underlying)
         );
         this.social.courted(rep.id(), pay.like(), pay.familiarity());
         if (habituateDue && pay.familiarity() > 0.0F) {
            this.moment(ExpressionKey.body(ExpressionKey.Body.TOUCH_ACCEPT));
         }
      }

      if (this.courting(handle, rep)) {
         Courtship.Act together = !handle.asleep() && this.wants.want() != Wants.Want.TIRED ? Courtship.Act.WALK : Courtship.Act.REST;
         if (acts(handle).recognises(together == Courtship.Act.REST ? Check.Engagement.REST : Check.Engagement.WALK)) {
            Courtship.Kept kept = this.courtship.together(rep.id(), together, this.calm(rep) && gap <= 16.0, handle.currentMode() == MoveMode.AIR, elapsed);
            if (kept.ticks() > 0) {
               this.court(handle, temper, rep, together, (float)kept.ticks() / CourtshipTuning.COMPANY_TICKS.i(), 0.0F, false, kept.answers());
            }
         }
      }

      if (rep.visible()) {
         if (habituateDue && !company && !walledIn(handle) && !struck(rep, pass.now)) {
            this.social.habituate(rep.id());
         }

         if (habituateDue && keeper(handle, rep) && !guest(handle, rep) && this.calm(rep) && gap <= 16.0) {
            this.keep(rep.id(), Courtship.Act.COMPANY, 1.0F, 0.0F);
            if (handle.asleep() && gap <= 8.0) {
               this.keep(rep.id(), Courtship.Act.REST, 1.0F, 0.0F);
            }

            if (rep.lastVelocity().horizontalDistance() > 0.05 && handle.velocity().horizontalDistance() > 0.05) {
               this.keep(rep.id(), Courtship.Act.WALK, 1.0F, 0.0F);
            }
         }

         boolean peaceful = habituateDue && !struck(rep, pass.now) && PairSession.find(handle.faunaId(), rep.id()) == null;
         if (peaceful && household(handle, rep)) {
            this.social.warm(rep.id(), this.householdWarmth(handle, temper, rep), Bend.packLine(underlying, Courtship.comfort(temper)));
         } else if (peaceful && rep.word() > 0.0F) {
            float paid = this.householdWarmth(handle, temper, rep)
               * this.obedience.away()
               * Mth.clamp(this.social.of(rep.id()).familiarity() / SocialBookTuning.KEEP_FAMILIAR.f(), 0.0F, 1.0F)
               * (1.0F - Mth.clamp(rep.heat(), 0.0F, 1.0F));
            this.social.warm(rep.id(), paid, Bend.ignoreLine(underlying, Courtship.comfort(temper)));
            MindLog.event(
               speciesName(handle),
               handle.faunaId(),
               rep.id(),
               String.format("WARM %.3f like=%.2f word=%.2f", paid, this.social.of(rep.id()).like(), rep.word()),
               handle.gameTime()
            );
         } else if (peaceful && this.companyKeeps(handle, rep, underlying)) {
            this.social
               .warm(
                  rep.id(),
                  SocialBookTuning.HOUSEHOLD_LIKE_PER_PERIOD.f() / SocialBookTuning.WILD_KIN_PERIOD_MULTIPLE.f(),
                  Bend.packLine(underlying.intensity())
               );
         }

         if (habituateDue && !rep.isPlayer() && rep.answers() && (playingWith(handle, rep) || this.sharesToy(handle, rep))) {
            this.social
               .warm(rep.id(), SocialBookTuning.PLAY_LIKE_PER_PERIOD.f(), Bend.packLine(underlying, household(handle, rep) ? Courtship.comfort(temper) : 0.0F));
            this.social.habituate(rep.id());
         }
      }
   }

   private void surroundings(KnowledgePass pass) {
      AnimalHandle handle = pass.handle;
      long now = pass.now;
      float space = pass.space;

      for (Faculty faculty : this.faculties) {
         faculty.settle(pass);
      }

      this.provisions(handle, space, now);
      this.rebuffed.clear();
   }

   private void remember(KnowledgePass pass) {
      AnimalHandle handle = pass.handle;
      long now = pass.now;
      Temper temper = pass.temper;
      SpeciesProfile species = pass.species;
      this.social.age(now, Halter.of(handle).ownerId(), this.known::containsKey);
      this.forgiveOwner(handle, now);
      UUID ownerId = Halter.of(handle).ownerId();
      Representation ownerRep = ownerId == null ? null : this.known.get(ownerId);
      float worstAlarm = 0.0F;
      float fright = 0.0F;
      float anger = 0.0F;

      for (Representation rep : this.known.values()) {
         worstAlarm = Math.max(worstAlarm, rep.alarm());
         fright += rep.alarm() * rep.fearShare();
         anger = Math.max(anger, rep.heat() * rep.find(now));
      }

      Relation ownerRelation = ownerRep == null ? null : ownerRep.relation();
      this.estranged = ownerRelation != null && Bend.isNegative(ownerRelation.type());
      this.estrangement = this.estranged ? ownerRelation.intensity() : 0.0F;
      float aggression = temper.get(Trait.AGGRESSION);
      float steadied = this.courage(handle, temper);
      this.obedience
         .integrate(
            now,
            ownerId == null ? 0.0F : this.social.of(ownerId).bond(),
            1.0F - temper.get(Trait.NERVOUSNESS),
            temper.get(Trait.SYMPATHY),
            temper.get(Trait.BRAVERY),
            ownerRep == null ? 0.0F : ownerRep.find(now),
            worstAlarm,
            ownerRep == null ? 0.0F : this.faculty(Places.class).map(p -> p.dangerAt(ownerRep.lastKnownPos(), now)).orElse(0.0F),
            Compliance.temper(
               handle.hungerLevel(),
               this.wants.tired(),
               Mth.clamp(fright, 0.0F, 1.0F),
               anger,
               SurvivalTuning.preyLine(aggression),
               BidShape.threshold(1.0F - steadied, SurvivalTuning.THREAT_THETA_TIMID.f(), SurvivalTuning.THREAT_THETA_BOLD.f()),
               SocialTuning.RIVAL_THETA.at(aggression)
            ),
            this.estranged,
            this.estrangement
         );
      this.forget(now, species.social().forgetTicks());
      this.evict(now, species.social().trackerCapacity());
   }

   Representation meet(UUID id, String typeKey, boolean sameSpecies, Relation speciesWord, Vec3 position, long now) {
      this.social.saw(id, now);
      Relation staticRelation = speciesWord;
      if (speciesWord.type() != RelationType.EATS && typeKey != null) {
         this.social.kind(id, typeKey);
         staticRelation = Bend.kindWord(speciesWord, this.social.lean(typeKey, id));
      }

      Representation rep = new Representation(id, typeKey, sameSpecies, staticRelation, staticRelation, position, now);
      rep.hungry(this.hungry);
      this.introduceAtMeeting(rep);
      Relation band = this.social.band(id);
      rep.bendTo(band != null ? band : this.standing(rep));
      return rep;
   }

   private void introduceAtMeeting(Representation rep) {
      Relation species = rep.staticRelation();
      if (Bend.isNegative(species.type())) {
         this.introduce(rep);
      }
   }

   private void warmToTamesInSight(AnimalHandle handle, Temper temper, Representation feeder, float share) {
      float reserve = Courtship.comfort(temper);

      for (Representation other : this.known.values()) {
         boolean tame = household(handle, other);
         if (other != feeder && other.visible() && (tame || !(other.word() <= 0.0F))) {
            Relation base = this.standing(other);
            if (Bend.isNegative(base.type()) && other.relation().type() != RelationType.PACK) {
               this.social.warm(other.id(), SocialBookTuning.KINDNESS_LIKE.f() * share, tame ? Bend.packLine(base, reserve) : Bend.ignoreLine(base, reserve));
            }
         }
      }
   }

   private static boolean contested(AnimalHandle handle, Representation rep, boolean sameSpecies) {
      return sameSpecies && Halter.of(handle).ownerId() == null || household(handle, rep) || rep.staticRelation().type() == RelationType.RIVAL;
   }

   public static boolean household(AnimalHandle handle, Representation rep) {
      return household(Halter.of(handle).ownerId() != null, rep);
   }

   public static boolean household(boolean owned, Representation rep) {
      return owned && rep.owned();
   }

   private static boolean playingWith(AnimalHandle handle, Representation rep) {
      PairSession bout = PairSession.find(handle.faunaId(), rep.id());
      return bout != null && "play".equals(bout.kind());
   }

   private boolean sharesToy(AnimalHandle handle, Representation rep) {
      for (Representation toy : this.known.values()) {
         if (!toy.answers() && !toy.isPlayer() && playingWith(handle, toy) && playingWith(rep.id(), toy.id())) {
            return true;
         }
      }

      return false;
   }

   private static boolean playingWith(UUID animal, UUID toy) {
      PairSession bout = PairSession.find(animal, toy);
      return bout != null && "play".equals(bout.kind());
   }

   public void lookedAt(Representation rep) {
      this.introduce(rep);
      this.social.habituate(rep.id());
   }

   public void callOff(AnimalHandle handle, Representation rep, float word) {
      PairSession.close(handle.faunaId(), rep.id());
      this.toldOff.add(rep.id());
      this.bend(rep, Bend.calledOff(rep.relation(), word));
   }

   public boolean toldOff(UUID id) {
      return this.toldOff.contains(id);
   }

   public static boolean ownerAround(AnimalHandle handle, double senses) {
      Vec3 owner = Halter.of(handle).ownerPosition();
      return owner != null && owner.distanceTo(handle.bodyPosition()) <= senses;
   }

   private void takeSide(AnimalHandle handle, Witness seen, @Nullable Representation victim) {
      if (victim != null
         && Halter.of(handle).ownedBy(seen.attackerId())
         && !household(handle, victim)
         && Halter.of(handle).order() != Order.STAY
         && SocialBookTuning.bondLevel(this.social.of(seen.attackerId()).bond()) >= SocialBookTuning.SIDE_LEVEL.i()) {
         this.bend(victim, Bend.urgedOn(victim.relation(), Math.max(this.obedience.share(), ObedienceTuning.WORD_FLOOR.f()), victim.sameSpecies()));
         this.noteUrged(handle.gameTime());
      }
   }

   public void standDown(AnimalHandle handle) {
      for (Representation rep : List.copyOf(this.known.values())) {
         if (household(handle, rep) || !(rep.word() <= 0.0F)) {
            PairSession bout = PairSession.find(handle.faunaId(), rep.id());
            boolean disputing = bout != null && "territory_contest".equals(bout.kind());
            if (disputing || Bend.isFighting(rep.relation().type())) {
               boolean housemate = household(handle, rep);
               this.callOff(handle, rep, housemate ? 1.0F : this.obedience.listens());
               if (housemate) {
                  this.social.decided(rep.id(), handle.gameTime());
               }
            }
         }
      }
   }

   private boolean companyKeeps(AnimalHandle handle, Representation rep, Relation underlying) {
      if (!rep.sameSpecies() || rep.isPlayer()) {
         return false;
      } else if (Bend.isPressable(underlying.type())) {
         return false;
      } else {
         float line = SocialBookTuning.PERMANENT_BAND.f();
         if (this.social.of(rep.id()).like() >= line) {
            return true;
         } else {
            int cap = handle.species().social().bonds();
            return cap <= 0 || this.kithHeld(line) < cap;
         }
      }
   }

   private int kithHeld(float line) {
      int held = 0;

      for (Representation rep : this.known.values()) {
         if (this.social.of(rep.id()).like() >= line) {
            held++;
         }
      }

      return held;
   }

   void bend(Representation rep, Relation bent) {
      if (!bent.equals(rep.relation())) {
         rep.bendTo(bent);
         this.feelNow(
            rep,
            bent.type() == RelationType.AFRAID ? bent.intensity() : Math.min(this.liveFear(rep), 0.0F),
            Bend.isFighting(bent.type()) ? bent.intensity() : Math.min(this.liveAnger(rep), 0.0F)
         );
         if (Bend.isFighting(bent.type())) {
            this.social.angerTo(rep.id(), this.social.of(rep.id()).anger(), bent.type() == RelationType.RIVAL);
         }
      }
   }

   private void wear(Representation rep, Relation worn) {
      if (!worn.equals(rep.relation())) {
         rep.bendTo(worn);
      }
   }

   public void noteLostFight(UUID id, float fear) {
      Representation rep = this.known.get(id);
      if (rep != null) {
         if (this.lastHandle != null && household(this.lastHandle, rep)) {
            this.social.decided(id, this.lastHandle.gameTime());
         } else {
            float over = Math.max(rep.fear(), rep.anger());
            this.bend(rep, new Relation(RelationType.AFRAID, Mth.clamp(over + Mth.clamp(fear, 0.0F, 1.0F), 0.0F, 1.0F)));
            this.social.note(id, -fear * SocialBookTuning.DEFEAT_LIKE_SHARE.f(), fear);
         }
      }
   }

   public void noteWon(UUID id) {
      Representation rep = this.known.get(id);
      if (rep != null) {
         this.feelNow(rep, Math.min(this.liveFear(rep), 0.0F), this.liveAnger(rep));
      }

      if (this.social.of(id).fear() > 0.0F) {
         this.social.fearTo(id, 0.0F);
      }

      if (this.social.of(id).like() < 0.0F) {
         this.social.stage(id, 0.0F);
      }
   }

   public boolean peckingOrderHolds(UUID other, long gameTime) {
      return this.social.decidedWithin(other, gameTime, 168000L);
   }

   private static boolean disputing(AnimalHandle handle, Representation rep) {
      PairSession session = PairSession.find(handle.faunaId(), rep.id());
      return session != null && "territory_contest".equals(session.kind());
   }

   private void yieldBout(AnimalHandle handle, Temper temper, Representation rep) {
      if (disputing(handle, rep)) {
         PairSession session = PairSession.find(handle.faunaId(), rep.id());
         if (session.leader() == null) {
            float bravery = Courage.of(temper, this.all(), handle.bodyPosition());
            if (rep.relation().type() == RelationType.AFRAID || Duel.yields(handle.healthFraction(), bravery, 0.0F)) {
               session.setLeader(rep.id());
               this.noteLostFight(rep.id(), Mth.clamp(1.0F - handle.healthFraction(), 0.0F, 1.0F));
            }
         }
      }
   }

   public void noteSettledWith(UUID other) {
      Representation rep = this.known.get(other);
      if (rep != null && !rep.isPlayer()) {
         if (this.lastHandle != null && household(this.lastHandle, rep)) {
            this.social.warm(other, SocialBookTuning.KINDNESS_LIKE.f(), Bend.packLine(rep.staticRelation().intensity()));
            this.social.habituate(other);
            this.social.decided(other, this.lastHandle.gameTime());
         } else if (rep.sameSpecies()) {
            Relation underlying = rep.staticRelation();
            float line = SocialBookTuning.PERMANENT_BAND.f();
            if (this.social.of(other).like() < line) {
               int cap = this.lastHandle == null ? 0 : this.lastHandle.species().social().bonds();
               if (cap > 0 && this.kithHeld(line) >= cap) {
                  return;
               }
            }

            this.social.warm(other, SocialBookTuning.SETTLED_LIKE.f(), Bend.packLine(underlying.intensity()));
         }
      }
   }

   public void notePlayedWith(UUID id) {
      Representation rep = this.known.get(id);
      if (rep != null) {
         if (this.lastHandle != null && keeper(this.lastHandle, rep)) {
            this.keep(id, Courtship.Act.TAG, 1.0F, this.wants.content());
         } else {
            this.social.note(id, SocialBookTuning.KINDNESS_LIKE.f() * SocialBookTuning.PLAYED_LIKE_SHARE.f(), 0.0F);
         }
      }
   }

   public void noteKilled(UUID victimId, UUID killerId, Kind killerKind, Vec3 where, long now) {
      if (!killerId.equals(victimId)) {
         if (this.caresAbout(victimId)) {
            this.edits++;
            Representation rep = this.known
               .computeIfAbsent(killerId, id -> this.meet(id, killerKind.typeKey(), killerKind.sameSpecies(), this.species(killerKind), where, now));
            this.bend(rep, Bend.defendingFriend(rep.relation(), 1.0F, killerKind.sameSpecies()));
         }
      }
   }

   private Relation species(Kind kind) {
      return this.lastSpecies == null ? Relation.NONE : this.lastSpecies.relationTo(kind);
   }

   public float goodwill(Representation rep) {
      SocialBook.Opinion row = this.social.of(rep.id());
      return Bend.goodwill(row.like(), row.familiarity(), rep.relation());
   }

   private float strayKept(Representation striker, @Nullable UUID markId) {
      Representation mark = markId == null ? null : this.known.get(markId);
      return Bend.strayKept(this.goodwill(striker), mark == null ? 0.0F : mark.anger());
   }

   public boolean caresAbout(UUID id) {
      Representation rep = this.known.get(id);
      return rep != null && rep.relation().type() == RelationType.PACK ? true : this.social.of(id).like() > SocialBookTuning.PERMANENT_BAND.f();
   }

   public SocialBook social() {
      return this.social;
   }

   public Vec3 estimate(Representation rep, long now, SpeciesProfile species) {
      return this.estimator.estimate(rep, now, species.senses().sightRadius());
   }

   @Nullable
   public Representation of(UUID id) {
      return this.known.get(id);
   }

   public void forget(UUID id) {
      this.forget(id, false);
   }

   public void forget(UUID id, boolean mayReturn) {
      this.edits++;
      this.known.remove(id);
      if (!mayReturn) {
         this.social.forget(id);
      }
   }

   public void noteUnreachable(UUID id, long now) {
      Representation rep = this.known.get(id);
      if (rep != null) {
         rep.couldNotReach(now);
      }
   }

   public void noteReachable(UUID id) {
      Representation rep = this.known.get(id);
      if (rep != null) {
         rep.canReach();
      }
   }

   public boolean forceRelation(UUID id, RelationType type, float intensity) {
      Representation rep = this.known.get(id);
      if (rep == null) {
         return false;
      } else {
         this.bend(rep, new Relation(type, intensity));
         return true;
      }
   }

   public float forceManner(UUID id, float attribution) {
      Representation rep = this.known.get(id);
      if (rep == null) {
         return -1.0F;
      } else {
         float pressure = Mth.clamp(attribution, 0.0F, 1.0F);
         rep.updatePressure(pressure);
         return rep.manner();
      }
   }

   public void noteRebuffed(UUID id) {
      this.rebuffed.add(id);
   }

   public boolean forceCrowd(UUID id, float level, long until) {
      if (!this.known.containsKey(id)) {
         return false;
      } else {
         this.crowdPin.hold(id, Mth.clamp(level, 0.0F, 1.0F), until);
         return true;
      }
   }

   public boolean forceWord(UUID id, float level, long until) {
      if (!this.known.containsKey(id)) {
         return false;
      } else {
         this.wordPin.hold(id, Mth.clamp(level, 0.0F, KnowTuning.OFFER_SHADE_MAX.f()), until);
         return true;
      }
   }

   private float offering(Representation courter, TamingMatrix matrix, SpeciesProfile species, float hunger) {
      if (!courter.isPlayer()) {
         return 0.0F;
      } else {
         float worth = Courtship.beg(this.offerWorth(courter, matrix, species), hunger);
         if (worth <= 0.0F) {
            return 0.0F;
         } else {
            float pressure = Manner.pressureFactor(courter.manner());
            return Math.min(Mth.clamp(worth * (1.0F - pressure * pressure), 0.0F, 1.0F), KnowTuning.OFFER_SHADE_MAX.f());
         }
      }
   }

   private float offerWorth(Representation courter, TamingMatrix matrix, SpeciesProfile species) {
      float best = 0.0F;
      float liveprey = Courtship.preyCraving(matrix);
      if (liveprey > 0.0F && this.offersPrey(courter, species)) {
         best = liveprey;
      }

      for (Larder.Offer offer : this.faculty(Larder.class).map(Larder::offers).orElse(List.of())) {
         if (courter.id().equals(offer.holder())) {
            float craving = Mth.clamp(offer.craving(), 0.0F, 1.0F);
            if (craving > best) {
               best = craving;
            }
         }
      }

      return best;
   }

   private boolean offersPrey(Representation courter, SpeciesProfile species) {
      for (Kind kind : courter.leads()) {
         if (species.relationTo(kind).type() == RelationType.EATS) {
            return true;
         }
      }

      UUID id = courter.id();

      for (Representation rep : this.known.values()) {
         if (rep.relation().type() == RelationType.EATS) {
            if (id.equals(rep.leashHolder())) {
               return true;
            }

            if (id.equals(rep.providedBy())) {
               return true;
            }
         }
      }

      return false;
   }

   private void provisions(AnimalHandle handle, float space, long now) {
      float liveprey = Valence.weightOf(Halter.of(handle).tamingMatrix().act("live_prey"));

      for (Representation rep : this.known.values()) {
         boolean held = rep.tethered() || rep.leashHolder() != null;
         if (held && rep.relation().type() == RelationType.EATS && !(liveprey <= 0.0F)) {
            UUID lead = rep.leashHolder();
            float loom = Larder.loom(
               this.estimate(rep, now, handle.species()),
               space,
               (Iterable<Representation>)(lead == null ? this.known.values() : this.known.values().stream().filter(r -> !r.id().equals(lead)).toList()),
               rep.id()
            );
            Representation holder = lead == null ? null : this.known.get(lead);
            if (holder != null) {
               loom = Math.max(loom, Manner.pressureFactor(holder.manner()));
            }

            float before = rep.provided();
            rep.updateProvision(Mth.clamp(liveprey * (1.0F - loom), 0.0F, 1.0F), loom);
            if (before <= 0.0F && rep.provided() > 0.0F) {
               this.moment(ExpressionKey.body(ExpressionKey.Body.HUNT_NOTICE));
            }
         } else {
            rep.updateProvision(0.0F, 0.0F);
         }
      }
   }

   @Nullable
   public Representation about(UUID id) {
      return this.known.get(id);
   }

   public Collection<Representation> all() {
      return this.known.values();
   }

   public int edits() {
      return this.edits;
   }

   public List<Representation> byFind(long now) {
      List<Representation> out = new ArrayList<>(this.known.values());
      out.sort((a, b) -> Float.compare(b.find(now), a.find(now)));
      return out;
   }

   public int size() {
      return this.known.size();
   }

   private void forget(long now, int forgetTicks) {
      UUID owner = this.lastHandle == null ? null : Halter.of(this.lastHandle).ownerId();
      this.known
         .values()
         .removeIf(
            rep -> !rep.visible()
               && !rep.id().equals(owner)
               && (float)rep.age(now) > forgetTicks * Representation.memoryShare(this.social.of(rep.id()).familiarity())
         );
   }

   private void evict(long now, int capacity) {
      if (this.known.size() > capacity) {
         List<Representation> candidates = new ArrayList<>(this.known.values());
         UUID owner = this.lastHandle == null ? null : Halter.of(this.lastHandle).ownerId();
         candidates.removeIf(rep -> rep.visible() || rep.id().equals(owner));
         candidates.sort(
            (a, b) -> Float.compare(a.evictionScore(now, this.social.of(a.id()).familiarity()), b.evictionScore(now, this.social.of(b.id()).familiarity()))
         );
         int excess = this.known.size() - capacity;

         for (int i = 0; i < excess && i < candidates.size(); i++) {
            this.known.remove(candidates.get(i).id());
         }
      }
   }

   private record Moment(double gap, boolean closing, float retreat, boolean warned, boolean careful, float respect) {
   }

   private record Tempo(
      KnowledgePass pass,
      boolean cornered,
      Vec3 position,
      float sightRadius,
      long elapsed,
      boolean habituateDue,
      double retention,
      double fearRetention,
      double angerRetention,
      double pressRetention,
      boolean quarry,
      float caged,
      float calmed
   ) {
   }
}

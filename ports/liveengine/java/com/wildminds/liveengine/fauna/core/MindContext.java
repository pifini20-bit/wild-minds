package com.wildminds.liveengine.fauna.core;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.Gullet;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.Order;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;
import com.wildminds.liveengine.fauna.drive.DriveContext;
import com.wildminds.liveengine.fauna.drive.PlayDrive;
import com.wildminds.liveengine.fauna.drive.SocialTuning;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Beckons;
import com.wildminds.liveengine.fauna.know.Chests;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.know.Larder;
import com.wildminds.liveengine.fauna.know.Noises;
import com.wildminds.liveengine.fauna.know.ObedienceTuning;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.SocialBook;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;
import com.wildminds.liveengine.fauna.know.Territory;
import com.wildminds.liveengine.fauna.steer.Flock;

final class MindContext implements DriveContext {
   private final FaunaMind mind;
   private List<Representation> knownSnapshot;
   private int knownEdits = Integer.MIN_VALUE;
   private long knownAge = Long.MIN_VALUE;

   MindContext(FaunaMind mind) {
      this.mind = mind;
   }

   @Override
   public long age() {
      return this.mind.age();
   }

   @Override
   public float speciesWeight(String driveId) {
      return this.mind.handle().species().driveWeight(driveId);
   }

   @Override
   public SpeciesProfile.Smoothing smoothing(String driveId) {
      return this.mind.handle().species().smoothingFor(driveId);
   }

   @Override
   public float reservoir(String name) {
      return this.mind.reservoirs().level(name);
   }

   @Override
   public float trait(Trait trait) {
      return this.mind.temper().get(trait);
   }

   @Override
   public List<Representation> known() {
      int edits = this.mind.knowledge().edits();
      long age = this.mind.age();
      if (this.knownSnapshot == null || this.knownEdits != edits || this.knownAge != age) {
         List<Representation> there = new ArrayList<>();

         for (Representation rep : this.mind.knowledge().all()) {
            if (!rep.lost()) {
               there.add(rep);
            }
         }

         this.knownSnapshot = List.copyOf(there);
         this.knownEdits = edits;
         this.knownAge = age;
      }

      return this.knownSnapshot;
   }

   @Override
   public List<Larder.Morsel> morsels() {
      return this.mind.knowledge().faculty(Larder.class).map(Larder::morsels).orElse(List.of());
   }

   @Override
   public List<Larder.Offer> offers() {
      return this.mind.knowledge().faculty(Larder.class).map(Larder::offers).orElse(List.of());
   }

   @Override
   public Vec3 estimate(Representation rep) {
      return this.mind.knowledge().estimate(rep, this.mind.age(), this.mind.handle().species());
   }

   @Override
   public Vec3 position() {
      return this.mind.handle().bodyPosition();
   }

   @Override
   public float draw(long salt) {
      return Seeds.unit(this.mind.handle().faunaId(), salt);
   }

   @Override
   public float healthFraction() {
      return this.mind.handle().healthFraction();
   }

   @Override
   public SocialBook.Opinion opinion(UUID id) {
      return this.mind.knowledge().social().of(id);
   }

   @Override
   public Order order() {
      return Halter.of(this.mind.handle()).order();
   }

   @Override
   public Vec3 home() {
      return Halter.of(this.mind.handle()).home();
   }

   @Override
   public boolean carriesGift() {
      return Halter.of(this.mind.handle()).carriesGift();
   }

   @Override
   public Vec3 giftInSight() {
      return Halter.of(this.mind.handle()).giftInSight();
   }

   @Override
   public boolean ownerFalling() {
      return Halter.of(this.mind.handle()).ownerFalling();
   }

   @Override
   public boolean holdsOwner() {
      return Halter.of(this.mind.handle()).holdsOwner();
   }

   @Override
   public boolean unlocked(String driveId) {
      UUID owner = Halter.of(this.mind.handle()).ownerId();
      if (owner == null) {
         return false;
      } else {
         Integer level = this.mind.handle().species().drives().gates().get(driveId);
         return level == null || SocialBookTuning.bondLevel(this.mind.knowledge().social().of(owner).bond()) >= level;
      }
   }

   @Override
   public float listening() {
      return this.mind.knowledge().obedience().listens();
   }

   @Override
   public float calm(UUID other) {
      Knowledge knowledge = this.mind.knowledge();
      if (Halter.of(this.mind.handle()).ownerId() != null
         && !Halter.of(this.mind.handle()).riddenBy(Halter.of(this.mind.handle()).ownerId())
         && !knowledge.urged()
         && Knowledge.ownerAround(this.mind.handle(), this.sightRange())) {
         float held = knowledge.obedience().settled() ? knowledge.obedience().share() : 1.0F;
         return knowledge.toldOff(other) ? knowledge.obedience().cap() : held * ObedienceTuning.calm(this.order() == Order.FREE);
      } else {
         return 0.0F;
      }
   }

   @Override
   public float restraint(String driveId) {
      if (Halter.of(this.mind.handle()).ownerId() != null && !Halter.of(this.mind.handle()).riddenBy(Halter.of(this.mind.handle()).ownerId())) {
         float held = this.mind.knowledge().obedience().settled() ? this.mind.knowledge().obedience().share() : 1.0F;
         return held * ObedienceTuning.held(driveId, this.order() == Order.FREE);
      } else {
         return 0.0F;
      }
   }

   @Override
   public boolean owned() {
      return Halter.of(this.mind.handle()).ownerId() != null;
   }

   @Override
   public UUID unwelcomeRider() {
      return Halter.of(this.mind.handle()).unwelcomeRider();
   }

   @Override
   public boolean carrying() {
      return Halter.of(this.mind.handle()).carrying();
   }

   @Override
   public float mysteryCount() {
      return this.mind.knowledge().faculty(Noises.class).map(Noises::count).orElse(0.0F);
   }

   @Override
   public float mysteryMeals() {
      return this.mind.knowledge().faculty(Noises.class).map(Noises::meals).orElse(0.0F);
   }

   @Nullable
   @Override
   public Vec3 mysteryPoint() {
      return this.mind.knowledge().faculty(Noises.class).map(Noises::point).orElse(null);
   }

   @Override
   public float freshGround() {
      return !this.mind.handle().species().social().territorial()
         ? 1.0F
         : this.mind
            .knowledge()
            .faculty(Territory.class)
            .map(terr -> Math.max(0.2F, 1.0F - terr.homeAdvantage(this.mind.handle().bodyPosition())))
            .orElse(1.0F);
   }

   @Override
   public float sleepPhase() {
      return this.mind.sleepPhase();
   }

   @Override
   public boolean asleep() {
      return this.mind.handle().asleep();
   }

   @Override
   public float contagion() {
      return this.mind.contagion();
   }

   @Override
   public float courage() {
      return this.mind.knowledge().courage(this.mind.handle(), this.mind.temper());
   }

   @Override
   public double sightRange() {
      return this.mind.handle().senses().sightRadius();
   }

   @Override
   public double flockRadius() {
      return Flock.cohesionRadius(this.mind.handle());
   }

   @Override
   public boolean settledWith(UUID other) {
      return PairSession.settledRecently(this.mind.handle().faunaId(), other, "territory_contest", this.mind.handle().gameTime(), 1200L)
         || this.mind.knowledge().peckingOrderHolds(other, this.mind.handle().gameTime());
   }

   @Override
   public boolean playedWith(UUID other) {
      return PairSession.settledRecently(
         this.mind.handle().faunaId(), other, "play", this.mind.handle().gameTime(), SocialTuning.playedCooldownTicks(PlayDrive.appetite(this))
      );
   }

   @Override
   public boolean playingWith(UUID other) {
      PairSession open = PairSession.find(this.mind.handle().faunaId(), other);
      return open != null && "play".equals(open.kind());
   }

   @Override
   public boolean sparringWith(UUID other) {
      PairSession open = PairSession.find(this.mind.handle().faunaId(), other);
      return open != null && "spar".equals(open.kind());
   }

   @Override
   public boolean sparredWith(UUID other) {
      return PairSession.settledRecently(this.mind.handle().faunaId(), other, "spar", this.mind.handle().gameTime(), 600L);
   }

   @Override
   public boolean disputeOpenWith(UUID other) {
      PairSession session = PairSession.find(this.mind.handle().faunaId(), other);
      return session != null && "territory_contest".equals(session.kind());
   }

   @Override
   public float territoryBase() {
      return this.mind.handle().species().social().territoryRadius();
   }

   @Override
   public float stuckPressure() {
      return this.mind.stuckPressure();
   }

   @Override
   public boolean trapped() {
      return this.mind.pocket().trapped();
   }

   @Override
   public float cageFear() {
      return this.mind.caged() * (1.0F - this.mind.knowledge().fightShare(this.mind.handle()));
   }

   @Override
   public Vec3 cage() {
      return this.mind.caged() > 0.0F ? this.mind.pocket().centre() : null;
   }

   @Nullable
   @Override
   public UUID loot() {
      return this.mind.handle().endowed(Gullet.class).map(Gullet::loot).orElse(null);
   }

   @Nullable
   @Override
   public UUID perchInvitation() {
      return this.mind.knowledge().faculty(Beckons.class).map(Beckons::invitation).orElse(null);
   }

   @Override
   public boolean perched() {
      return Halter.of(this.mind.handle()).perched();
   }

   @Override
   public List<Chests.Chest> chests() {
      return this.mind.knowledge().faculty(Chests.class).map(Chests::all).orElse(List.of());
   }
}

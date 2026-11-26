package com.wildminds.fauna;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a creature knows (Dragons Library's fauna.know.Knowledge, its perception and memory, without what a tamed one
 * keeps of its owner): a Representation of each creature it has seen, updated four times a second from what it can see
 * (in its sight range, in line of sight, or very near); the stimuli that move its feelings (being hurt, a stranger
 * rushing at it, a monster near, seeing its kin hurt and by whom); and places: where it was hurt (danger, for five
 * minutes) and the ground it has been over (so it knows where is new).
 */
public final class Knowledge {
   static final int SENSE_EVERY = 5;
   static final double MARK_RADIUS = 6.0;
   static final int MARK_TICKS = 6000;
   static final int CELL = 32;
   private final Map<UUID, Representation> known = new LinkedHashMap<>();
   private final LinkedHashSet<Long> visited = new LinkedHashSet<>();
   private final List<Mark> dangers = new ArrayList<>();

   /** A place it was hurt, and until when it minds it. */
   record Mark(Vec3 at, long until) {
   }

   public Collection<Representation> all() {
      return this.known.values();
   }

   public @Nullable Representation get(UUID id) {
      return this.known.get(id);
   }

   void sense(FaunaMind mind) {
      Mob body = mind.body();
      long now = mind.age();
      for (Representation r : this.known.values()) {
         r.visible = false;
      }

      double sight = mind.sight();
      float caught = 0.0F;
      Vec3 flight = Vec3.ZERO;
      AABB box = body.getBoundingBox().inflate(sight);
      for (LivingEntity e : body.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != body && e.isAlive() && !e.isSpectator())) {
         double gap = e.distanceTo(body);
         if (gap > sight || gap > 8.0 && !body.hasLineOfSight(e)) {
            continue;
         }

         Representation r = this.known.computeIfAbsent(e.getUUID(), id -> new Representation(id, e.getId(), e instanceof Player, e.getType() == body.getType(),
            e instanceof Enemy, e.position(), now));
         long dt = Math.max(1L, now - r.seenAt);
         r.vel = dt <= SENSE_EVERY * 2 ? e.position().subtract(r.pos).scale(1.0 / dt) : Vec3.ZERO;
         r.pos = e.position();
         r.seenAt = now;
         r.visible = true;
         r.fearShare = mind.fearShare(e);
         double space = mind.personalSpace() + e.getBbWidth() * 0.5;
         boolean calm = mind.calm(e);
         r.crowding = calm ? 0.0F : (float)Mth.clamp((space - gap) / space, 0.0, 1.0);
         if (!calm) {
            this.stimuli(mind, e, r, gap);
         }

         // a stampede: the fear of its kin near, caught (weaker at each remove, so it dies away with its cause)
         FaunaMind km = mind.catchesFear && r.kin && gap < 16.0 ? FaunaMind.of(e) : null;
         if (km != null && km.fear() > 0.05F) {
            float f = km.fear() * 0.6F * (0.5F + 0.5F * mind.trait(Trait.SYMPATHY)) * (0.6F + 0.4F * mind.trait(Trait.NERVOUSNESS));
            caught = Math.max(caught, f);
            flight = flight.add(r.vel.multiply(1.0, 0.0, 1.0).scale(km.fear()));
         }
      }

      mind.contagion = caught;
      mind.kinFlight = flight.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flight.normalize();
      // what has long been out of sight, and does not matter, is forgotten
      this.known.values().removeIf(r -> !r.visible && now - r.seenAt > 1200L && r.alarm < 0.02F && r.anger < 0.02F
         && (r.familiarity < 0.3F || now - r.seenAt > 12000L));
      this.dangers.removeIf(m -> m.until < now);
      this.visit(body.position());
   }

   /** What it sees moves it. */
   private void stimuli(FaunaMind mind, LivingEntity e, Representation r, double gap) {
      boolean harmless = e instanceof Player p && (p.isCreative() || p.isSpectator());
      float nervous = mind.trait(Trait.NERVOUSNESS);
      if (!r.kin && !harmless) {
         // a stranger rushing at it, near: startled (less by one it knows)
         Vec3 toMe = mind.body().position().subtract(r.pos);
         double closing = toMe.lengthSqr() < 1.0E-4 ? 0.0 : r.vel.dot(toMe.normalize());
         // (a sprint startles; a walk startles only the nervous; one creeping up does not)
         if (gap < 16.0 && closing > 0.27 - 0.1 * nervous) {
            r.alarm += (float)(0.25 * Math.min(1.0, closing / 0.3)) * (0.4F + nervous) * (1.0F - r.familiarity);
         }

         // a monster near
         if (r.hostile && gap < 16.0) {
            r.alarm += 0.04F * (0.5F + nervous);
         }

         // near, doing no harm, it grows familiar
         if (gap < mind.sight() * 0.5 && r.alarm < 0.15F && r.anger < 0.15F) {
            r.familiarity = Math.min(1.0F, r.familiarity + 0.0025F);
         }
      }

      // its kin hurt, before its eyes: alarm at whoever did it, and, in the loyal and fierce, anger
      if (r.kin && e.getLastHurtByMob() != null && e.getLastHurtByMob() != mind.body() && e.tickCount - e.getLastHurtByMobTimestamp() < SENSE_EVERY * 2) {
         LivingEntity attacker = e.getLastHurtByMob();
         Representation a = this.known.get(attacker.getUUID());
         if (a != null) {
            a.alarm += 0.08F * (1.2F - mind.trait(Trait.BRAVERY));
            a.anger += 0.08F * mind.trait(Trait.SYMPATHY) * (0.4F + mind.trait(Trait.AGGRESSION));
            a.familiarity *= 0.9F;
         }
      }
   }

   /** Hurt by {@code attacker} (null: by nothing it saw): alarm and anger at it, by temper; and the place is marked. */
   void hurtBy(FaunaMind mind, @Nullable LivingEntity attacker, float amount) {
      Mob body = mind.body();
      float share = Mth.clamp(amount / Math.max(1.0F, body.getMaxHealth()) * 4.0F, 0.15F, 1.0F);
      this.dangers.add(new Mark(body.position(), mind.age() + MARK_TICKS));
      if (attacker == null || attacker == body) {
         return;
      }

      long now = mind.age();
      Representation r = this.known.computeIfAbsent(attacker.getUUID(), id -> new Representation(id, attacker.getId(), attacker instanceof Player,
         attacker.getType() == body.getType(), attacker instanceof Enemy, attacker.position(), now));
      r.pos = attacker.position();
      r.seenAt = now;
      r.visible = true;
      r.fearShare = mind.fearShare(attacker);
      r.alarm += share * (1.1F - mind.trait(Trait.BRAVERY));
      r.anger += share * (0.35F + mind.trait(Trait.AGGRESSION));
      r.heat = Math.min(1.0F, r.heat + share);
      r.familiarity *= 0.3F;
      r.hurtUsAt = now;
   }

   /** Moved about {@code e} by what it saw or heard of it (a warning, a death): alarm and anger added. */
   public void feel(FaunaMind mind, LivingEntity e, float alarm, float anger) {
      long now = mind.age();
      Mob body = mind.body();
      Representation r = this.known.computeIfAbsent(e.getUUID(), id -> new Representation(id, e.getId(), e instanceof Player,
         e.getType() == body.getType(), e instanceof Enemy, e.position(), now));
      r.fearShare = mind.fearShare(e);
      r.alarm = Math.min(1.5F, r.alarm + alarm);
      r.anger = Math.min(1.5F, r.anger + anger);
      if (alarm + anger > 0.0F) {
         r.familiarity *= 0.6F;
      }
   }

   void decay(FaunaMind mind) {
      float alarmHalf = 400.0F * (0.6F + 0.8F * mind.trait(Trait.NERVOUSNESS));
      float angerHalf = 1200.0F * (0.5F + mind.trait(Trait.AGGRESSION));
      for (Representation r : this.known.values()) {
         r.decay(alarmHalf, angerHalf);
      }
   }

   /** How much a point minds of being hurt there: 1 at a mark, nothing beyond its radius. */
   public float dangerAt(Vec3 at) {
      float most = 0.0F;
      for (Mark m : this.dangers) {
         most = Math.max(most, (float)Mth.clamp(1.0 - m.at.distanceTo(at) / (MARK_RADIUS * 2.0), 0.0, 1.0));
      }

      return most;
   }

   private static long cell(Vec3 at) {
      return ((long)Mth.floor(at.x / CELL) << 32) ^ (Mth.floor(at.z / CELL) & 0xFFFFFFFFL);
   }

   void visit(Vec3 at) {
      long c = cell(at);
      this.visited.remove(c);
      this.visited.add(c);
      if (this.visited.size() > 128) {
         Iterator<Long> it = this.visited.iterator();
         it.next();
         it.remove();
      }
   }

   public boolean visited(Vec3 at) {
      return this.visited.contains(cell(at));
   }

   /** How new the ground round it is: the share of the eight cells about its own it has not been over lately. */
   public float freshGround(Vec3 at) {
      int fresh = 0;
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if ((dx != 0 || dz != 0) && !this.visited(at.add(dx * CELL, 0.0, dz * CELL))) {
               fresh++;
            }
         }
      }

      return fresh / 8.0F;
   }
}

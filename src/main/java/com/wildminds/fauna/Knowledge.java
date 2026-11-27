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

   /** Its knowledge of {@code e}: what it had, or new (its kind, whether it hunts this one). */
   Representation rep(FaunaMind mind, LivingEntity e, long now) {
      Mob body = mind.body();
      Representation r = this.known.computeIfAbsent(e.getUUID(), id -> {
         Representation n = new Representation(id, e.getId(), e instanceof Player, e.getType() == body.getType(), e instanceof Enemy, e.position(), now);
         n.predator = mind.species().predator(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
         return n;
      });
      r.entityId = e.getId();
      if (r.name.isEmpty() || now % 100L == 0L) {
         r.name = mind.nameOf(e);
      }

      return r;
   }

   /** One remembered from before (loaded with it): known by id, not yet seen in this world. */
   public void restore(UUID id, boolean player, boolean kin, String name, float familiarity, float alarm, float anger, long now) {
      Representation r = this.known.computeIfAbsent(id, k -> new Representation(k, -1, player, kin, false, Vec3.ZERO, now));
      r.name = name;
      r.familiarity = Math.max(r.familiarity, familiarity);
      r.alarm = Math.max(r.alarm, alarm);
      r.anger = Math.max(r.anger, anger);
      r.visible = false;
   }

   /** Those worth remembering (players and its kin it knows, or feels about), the most felt first, at most {@code max}. */
   public List<Representation> worthRemembering(int max) {
      List<Representation> out = new ArrayList<>();
      for (Representation r : this.known.values()) {
         if ((r.player || r.kin) && (r.familiarity >= 0.05F || r.alarm >= 0.05F || r.anger >= 0.05F)) {
            out.add(r);
         }
      }

      out.sort((a, b) -> Float.compare(b.familiarity + b.alarm + b.anger, a.familiarity + a.alarm + a.anger));
      return out.size() > max ? out.subList(0, max) : out;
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

         Representation r = this.rep(mind, e, now);
         long dt = Math.max(1L, now - r.seenAt);
         r.vel = dt <= SENSE_EVERY * 2 ? e.position().subtract(r.pos).scale(1.0 / dt) : Vec3.ZERO;
         r.pos = e.position();
         r.seenAt = now;
         r.visible = true;
         r.fearShare = mind.fearShare(e);
         r.young = e instanceof net.minecraft.world.entity.AgeableMob am && am.isBaby();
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
      // what has long been out of sight, and does not matter, is forgotten (players and its kin it knows, never)
      this.known.values().removeIf(r -> !r.visible && now - r.seenAt > 1200L && r.alarm < 0.02F && r.anger < 0.02F
         && ((r.player || r.kin) ? r.familiarity < 0.05F : r.familiarity < 0.3F || now - r.seenAt > 12000L));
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
            float startle = (float)(0.25 * Math.min(1.0, closing / 0.3)) * (0.4F + nervous) * (1.0F - r.familiarity);
            r.alarm += startle;
            if (startle > 0.05F) {
               mind.senses().startled(mind, e);
            }
         }

         // a monster near; a hunter of its kind in sight (more as it comes on)
         if (r.hostile && gap < 16.0) {
            r.alarm += 0.04F * (0.5F + nervous);
         }

         if (mind.fearsHunters && r.predator > 0.0F && gap < mind.sight() * 0.75) {
            r.alarm += 0.05F * r.predator * (0.5F + nervous) * (1.0F - 0.5F * r.familiarity) * (closing > 0.1 ? 2.5F : 1.0F);
         }

         // near its young, a monster or a hunter makes the bold and loyal angry (a mother's anger)
         if (mind.guardsYoung && (r.hostile || r.predator > 0.0F) && this.youngNear(e, 6.0)) {
            r.anger += 0.06F * (0.3F + mind.trait(Trait.AGGRESSION)) * mind.trait(Trait.SYMPATHY);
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
            // its young hurt: far more (a mother's anger, or her fear)
            boolean young = mind.guardsYoung && e instanceof net.minecraft.world.entity.AgeableMob am && am.isBaby();
            a.alarm += 0.08F * (1.2F - mind.trait(Trait.BRAVERY)) * (young ? 1.5F : 1.0F);
            a.anger += 0.08F * mind.trait(Trait.SYMPATHY) * (0.4F + mind.trait(Trait.AGGRESSION)) * (young ? 3.0F : 1.0F);
            a.familiarity *= 0.9F;
            mind.senses().witnessed(mind, e, attacker);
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
      Representation r = this.rep(mind, attacker, now);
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
      Representation r = this.rep(mind, e, mind.age());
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

   /** Whether any of its young (that it knows of, in sight) is within {@code within} of {@code e}. */
   private boolean youngNear(LivingEntity e, double within) {
      for (Representation k : this.known.values()) {
         if (k.kin && k.visible && k.young && k.pos.distanceTo(e.position()) < within) {
            return true;
         }
      }

      return false;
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

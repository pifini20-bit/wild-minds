package com.wildminds.animal;

import com.wildminds.Config;
import com.wildminds.fauna.Behavior;
import com.wildminds.fauna.Drives;
import com.wildminds.fauna.FaunaMind;
import com.wildminds.fauna.Representation;
import com.wildminds.fauna.Trait;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a vanilla animal does for each drive of its mind, on foot (the game's own pathfinding):
 * <ul>
 * <li>flee: away from all it fears, at its panic speed, with its herd (towards the others, and the way they run when it
 * only caught their fear);</li>
 * <li>engage: at what it is angry with (for those that fight with no attack of their own: the rest are given it as their
 * target, and attack as they do);</li>
 * <li>shoo: a few steps away from a stranger too close, watching them;</li>
 * <li>rejoin: back to its herd;</li>
 * <li>play: chasing one of its kin, and dashing off;</li>
 * <li>investigate: up to a stranger, to a careful distance, and stands looking at them;</li>
 * <li>stroll (wander, explore, rest): as a herd: the boldest leads, the others follow it, and all keep within the herd's
 * reach; exploring it heads for new ground; resting it gathers in and stands still.</li>
 * </ul>
 */
public final class HerdBehaviors {
   private HerdBehaviors() {
   }

   static @Nullable LivingEntity entity(PathfinderMob m, @Nullable Representation r) {
      return r != null && m.level().getEntity(r.entityId()) instanceof LivingEntity e && e.isAlive() ? e : null;
   }

   static boolean go(PathfinderMob m, @Nullable Vec3 to, double speed) {
      return to != null && m.getNavigation().moveTo(to.x, to.y, to.z, speed);
   }

   /** The herd's leader in sight: the most dominant of its kin about (itself if none is more). */
   static @Nullable LivingEntity leader(PathfinderMob m, FaunaMind mind) {
      LivingEntity best = null;
      float most = mind.trait(Trait.DOMINANCE);
      for (Representation r : mind.knowledge().all()) {
         if (r.kin() && r.visible()) {
            LivingEntity e = entity(m, r);
            FaunaMind km = e == null ? null : FaunaMind.of(e);
            if (km != null && km.trait(Trait.DOMINANCE) > most && !(e instanceof net.minecraft.world.entity.AgeableMob a && a.isBaby())) {
               most = km.trait(Trait.DOMINANCE);
               best = e;
            }
         }
      }

      return best;
   }

   /** Away from all it fears, at its panic speed, its herd with it. */
   static final class Flee implements Behavior<PathfinderMob> {
      private final double speed;
      private long next;

      Flee(double speed) {
         this.speed = speed;
      }

      @Override
      public void start(PathfinderMob m, FaunaMind mind) {
         this.next = 0L;
      }

      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         if (mind.age() < this.next && !m.getNavigation().isDone()) {
            return;
         }

         this.next = mind.age() + 20;
         List<Float> w = new ArrayList<>();
         List<Vec3> from = Drives.threatPoints(mind, w);
         Vec3 away = Vec3.ZERO;
         for (int i = 0; i < from.size(); i++) {
            Vec3 d = m.position().subtract(from.get(i)).multiply(1.0, 0.0, 1.0);
            away = away.add(d.lengthSqr() < 1.0E-4 ? Vec3.ZERO : d.normalize().scale(w.get(i)));
         }

         if (away.lengthSqr() < 1.0E-4) {
            // only their fear caught: the way the others run
            away = mind.kinFlight();
         }

         if (away.lengthSqr() < 1.0E-4) {
            away = Vec3.directionFromRotation(0.0F, m.getRandom().nextFloat() * 360.0F);
         }

         away = away.normalize();
         Vec3 centre = Config.get.animals.herding ? Drives.kinCentre(mind) : null;
         if (centre != null) {
            // together: a pull towards the herd
            Vec3 toHerd = centre.subtract(m.position()).multiply(1.0, 0.0, 1.0);
            if (toHerd.lengthSqr() > 4.0) {
               away = away.add(toHerd.normalize().scale(0.4 * mind.trait(Trait.SYMPATHY))).normalize();
            }
         }

         Vec3 target = m.position().add(away.scale(12.0));
         Vec3 p = LandRandomPos.getPosTowards(m, 12, 6, target);
         if (p == null && !from.isEmpty()) {
            p = LandRandomPos.getPosAway(m, 12, 6, from.get(0));
         }

         go(m, p == null ? target : p, this.speed);
      }
   }

   /** At what angers it: up to it, striking when within reach (for those with no attack of their own). */
   static final class Engage implements Behavior<PathfinderMob> {
      private @Nullable Representation foe;
      private int cooldown;

      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         this.foe = Drives.worstEnemy(mind, this.foe);
         LivingEntity e = entity(m, this.foe);
         if (e == null) {
            return;
         }

         m.getLookControl().setLookAt(e, 30.0F, 30.0F);
         if (mind.age() % 10 == 0) {
            m.getNavigation().moveTo(e, 1.3);
         }

         if (this.cooldown > 0) {
            this.cooldown--;
         } else if (m.isWithinMeleeAttackRange(e) && m.getSensing().hasLineOfSight(e) && m.level() instanceof ServerLevel level) {
            m.swing(InteractionHand.MAIN_HAND);
            m.doHurtTarget(level, e);
            this.cooldown = 20;
            this.foe.cool(0.8F);
         }
      }
   }

   /** A few steps from a stranger too close, watching them. */
   static final class Shoo implements Behavior<PathfinderMob> {
      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         LivingEntity e = entity(m, Drives.worstCrowder(mind));
         if (e == null) {
            return;
         }

         m.getLookControl().setLookAt(e, 30.0F, 30.0F);
         if (m.getNavigation().isDone()) {
            go(m, LandRandomPos.getPosAway(m, 6, 4, e.position()), AnimalMinds.pace(m));
         }
      }
   }

   /** Back to its herd. */
   static final class Rejoin implements Behavior<PathfinderMob> {
      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         Vec3 centre = Drives.kinCentre(mind);
         if (centre == null || mind.age() % 20 != 0 && !m.getNavigation().isDone()) {
            return;
         }

         double gap = centre.distanceTo(m.position());
         Vec3 p = gap < 10.0 ? centre : LandRandomPos.getPosTowards(m, 10, 6, centre);
         go(m, p == null ? centre : p, AnimalMinds.pace(m) * (gap > 2.0 * mind.flockRadius() ? 1.3 : 1.1));
      }
   }

   /** Chasing one of its kin, then dashing off, and round again. */
   static final class Play implements Behavior<PathfinderMob> {
      private @Nullable Representation mate;

      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         this.mate = Drives.playmate(mind, this.mate);
         LivingEntity e = entity(m, this.mate);
         if (e == null || !m.getNavigation().isDone() && mind.age() % 10 != 0) {
            return;
         }

         if (m.distanceTo(e) > 3.0) {
            m.getNavigation().moveTo(e, 1.3 * AnimalMinds.pace(m));
         } else {
            go(m, LandRandomPos.getPosAway(m, 7, 3, e.position()), 1.4 * AnimalMinds.pace(m));
            if (m.onGround() && m.getRandom().nextInt(3) == 0) {
               m.getJumpControl().jump();
            }
         }
      }
   }

   /** Up to a stranger, to a careful distance; there it stands looking at them. */
   static final class Investigate implements Behavior<PathfinderMob> {
      private @Nullable Representation subject;

      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         this.subject = Drives.curiosity(mind, this.subject);
         LivingEntity e = entity(m, this.subject);
         if (e == null) {
            return;
         }

         m.getLookControl().setLookAt(e, 20.0F, 20.0F);
         double standoff = mind.personalSpace() * 1.3 + 2.0;
         double gap = m.distanceTo(e);
         if (gap > standoff + 1.5) {
            if (mind.age() % 20 == 0 || m.getNavigation().isDone()) {
               Vec3 to = e.position().add(m.position().subtract(e.position()).normalize().scale(standoff));
               go(m, to, 0.8 * AnimalMinds.pace(m));
            }
         } else {
            m.getNavigation().stop();
         }
      }
   }

   /**
    * Strolling as a herd: the leader goes where it likes (exploring, towards new ground), the others follow it, keeping
    * in the herd; resting, it gathers in and stands still. With herding off, or alone, it strolls as the game has it.
    */
   static final class Stroll implements Behavior<PathfinderMob> {
      private long next;
      private Vec3 heading = Vec3.ZERO;

      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         boolean herding = Config.get.animals.herding && AnimalMinds.active(m);
         Vec3 centre = herding ? Drives.kinCentre(mind) : null;
         if (herding && mind.holds(Drives.REST) && Config.get.animals.rest) {
            // resting: in among the herd, then still
            if (centre != null && centre.distanceTo(m.position()) > mind.flockRadius() * 0.4) {
               if (m.getNavigation().isDone()) {
                  go(m, centre, 0.8 * AnimalMinds.pace(m));
               }
            } else {
               m.getNavigation().stop();
            }

            return;
         }

         if (mind.age() < this.next || !m.getNavigation().isDone() || m.getNoActionTime() >= 100) {
            return;
         }

         float energy = mind.trait(Trait.ENERGY);
         this.next = mind.age() + (long)((80 + m.getRandom().nextInt(200)) / (0.5F + energy));
         Vec3 p;
         LivingEntity leader = herding ? leader(m, mind) : null;
         if (leader != null) {
            // following the leader, somewhere about it
            double r = mind.flockRadius() * 0.5;
            Vec3 near = leader.position().add((m.getRandom().nextDouble() - 0.5) * r, 0.0, (m.getRandom().nextDouble() - 0.5) * r);
            p = m.distanceTo(leader) < 6.0 ? LandRandomPos.getPosTowards(m, 6, 4, near) : LandRandomPos.getPosTowards(m, 10, 6, near);
         } else if (herding && (mind.holds(Drives.EXPLORE) || centre != null)) {
            // leading (or exploring): on along its way, turning a little; not too far from the herd
            if (this.heading.lengthSqr() < 1.0E-4 || m.getRandom().nextInt(4) == 0) {
               this.heading = Vec3.directionFromRotation(0.0F, m.getRandom().nextFloat() * 360.0F);
            }

            double far = mind.holds(Drives.EXPLORE) ? 16.0 : 8.0;
            Vec3 aim = m.position().add(this.heading.scale(far));
            if (centre != null && !mind.holds(Drives.EXPLORE) && aim.distanceTo(centre) > mind.flockRadius()) {
               aim = centre;
            }

            p = LandRandomPos.getPosTowards(m, (int)far, 6, aim);
         } else {
            p = LandRandomPos.getPos(m, 10, 7);
         }

         go(m, p, AnimalMinds.pace(m));
      }
   }
}

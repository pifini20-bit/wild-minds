package com.wildminds.animal;

import com.wildminds.Config;
import com.wildminds.liveengine.Behavior;
import com.wildminds.liveengine.Drives;
import com.wildminds.liveengine.FaunaMind;
import com.wildminds.liveengine.Representation;
import com.wildminds.liveengine.Trait;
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

   /** What {@code id} eats where it grazes (the block it eats from, or the plant). */
   static java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> foodOf(String id) {
      java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> grass = s -> s.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
         || s.is(net.minecraft.world.level.block.Blocks.SHORT_GRASS) || s.is(net.minecraft.world.level.block.Blocks.TALL_GRASS)
         || s.is(net.minecraft.world.level.block.Blocks.FERN);
      return switch (id) {
         case "minecraft:mooshroom" -> grass.or(s -> s.is(net.minecraft.world.level.block.Blocks.MYCELIUM));
         case "minecraft:pig" -> grass.or(s -> s.is(net.minecraft.world.level.block.Blocks.DIRT) || s.is(net.minecraft.world.level.block.Blocks.COARSE_DIRT)
            || s.is(net.minecraft.world.level.block.Blocks.PODZOL) || s.is(net.minecraft.world.level.block.Blocks.ROOTED_DIRT));
         case "minecraft:chicken" -> grass.or(s -> s.is(net.minecraft.world.level.block.Blocks.DIRT) || s.is(net.minecraft.world.level.block.Blocks.COARSE_DIRT));
         case "minecraft:rabbit" -> grass.or(s -> s.is(net.minecraft.tags.BlockTags.SMALL_FLOWERS));
         default -> grass;
      };
   }

   /** Whether {@code at} is a place it can stand. */
   static boolean standable(PathfinderMob m, net.minecraft.core.BlockPos at) {
      var level = m.level();
      return level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
         && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) && level.getFluidState(at).isEmpty();
   }

   /**
    * The nearest places (rings outward from {@code here}, to {@code radius}) where {@code found} gives a place to stand;
    * all of those at the nearest ring that has any, so one of them can be taken at random.
    */
   static List<net.minecraft.core.BlockPos[]> nearest(net.minecraft.core.BlockPos here, int radius, int down, int up,
      java.util.function.Function<net.minecraft.core.BlockPos, net.minecraft.core.BlockPos[]> found) {
      List<net.minecraft.core.BlockPos[]> out = new ArrayList<>();
      var at = new net.minecraft.core.BlockPos.MutableBlockPos();
      for (int r = 0; r <= radius && out.isEmpty(); r++) {
         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                  continue;
               }

               for (int dy = -down; dy <= up; dy++) {
                  var hit = found.apply(at.set(here.getX() + dx, here.getY() + dy, here.getZ() + dz));
                  if (hit != null) {
                     out.add(hit);
                  }
               }
            }
         }
      }

      return out;
   }

   /**
    * Grazing: to what it eats near (the nearest of a few places looked at), head down, eating a while, then on a little;
    * where it finds nothing, it nibbles at what is under it.
    */
   static final class Graze implements Behavior<PathfinderMob> {
      private final java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> food;
      private net.minecraft.core.@Nullable BlockPos target;
      private net.minecraft.core.@Nullable BlockPos stand;
      private long until;
      private long nextLook;
      private int misses;
      private boolean eating;

      Graze(java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> food) {
         this.food = food;
      }

      @Override
      public void start(PathfinderMob m, FaunaMind mind) {
         this.target = null;
         this.nextLook = 0L;
      }

      private void look(PathfinderMob m, FaunaMind mind) {
         this.nextLook = mind.age() + 40;
         var level = m.level();
         // the nearest of what it eats (a plant: stood in; ground: stood on), one of them
         var found = nearest(m.blockPosition(), 10, 4, 3, at -> {
            var state = level.getBlockState(at);
            if (!this.food.test(state)) {
               return null;
            }

            var stand = state.getCollisionShape(level, at).isEmpty() ? at.immutable() : at.above();
            return standable(m, stand) ? new net.minecraft.core.BlockPos[]{at.immutable(), stand} : null;
         });
         if (found.isEmpty()) {
            this.target = null;
            this.misses++;
         } else {
            var pick = found.get(m.getRandom().nextInt(found.size()));
            this.target = pick[0];
            this.stand = pick[1];
            this.misses = 0;
         }

         // (it has a while to get there; once there, a while to eat)
         this.until = mind.age() + 300;
         this.eating = false;
      }

      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         if ((this.target == null || mind.age() > this.until) && mind.age() >= this.nextLook) {
            this.look(m, mind);
         }

         if (this.target == null || this.stand == null) {
            if (this.misses < 2) {
               return;
            }

            // nothing to be found: a nibble at what is underfoot (slower)
            m.getNavigation().stop();
            Vec3 down = m.position().add(m.getLookAngle().multiply(0.8, 0.0, 0.8));
            m.getLookControl().setLookAt(down.x, m.getY() - 0.5, down.z, 10.0F, 90.0F);
            if (m.tickCount % 4 == 0) {
               mind.eat();
            }

            return;
         }

         Vec3 standAt = Vec3.atBottomCenterOf(this.stand);
         if (m.position().distanceToSqr(standAt) > 2.0 * 2.0) {
            if (m.getNavigation().isDone() || mind.age() % 20 == 0) {
               go(m, standAt, 0.9 * AnimalMinds.pace(m));
            }

            return;
         }

         // head down, eating (a while here, then on a little)
         if (!this.eating) {
            this.eating = true;
            this.until = mind.age() + 80 + m.getRandom().nextInt(80);
         }

         m.getNavigation().stop();
         Vec3 at = Vec3.atCenterOf(this.target);
         m.getLookControl().setLookAt(at.x, this.target.getY() + 0.9, at.z, 10.0F, 90.0F);
         mind.eat();
         if (mind.age() % 15 == 0 && m.level() instanceof ServerLevel level) {
            var state = level.getBlockState(this.target);
            if (!state.isAir()) {
               level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, state),
                  at.x, this.target.getY() + 1.0, at.z, 3, 0.2, 0.05, 0.2, 0.05);
            }
         }
      }
   }

   /** Drinking: to the water's edge it knows of (looking about for one), head down to the water, drinking a while. */
   static final class Drink implements Behavior<PathfinderMob> {
      private net.minecraft.core.@Nullable BlockPos water;
      private net.minecraft.core.@Nullable BlockPos stand;

      @Override
      public void start(PathfinderMob m, FaunaMind mind) {
         this.water = null;
         var level = m.level();
         var found = nearest(m.blockPosition(), 16, 4, 2, at -> {
            if (!level.getFluidState(at).is(net.minecraft.tags.FluidTags.WATER) || !level.getBlockState(at.above()).isAir()) {
               return null;
            }

            for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
               var bank = at.relative(side);
               for (var stand : new net.minecraft.core.BlockPos[]{bank, bank.above()}) {
                  if (standable(m, stand)) {
                     return new net.minecraft.core.BlockPos[]{at.immutable(), stand.immutable()};
                  }
               }
            }

            return null;
         });
         if (!found.isEmpty()) {
            var pick = found.get(m.getRandom().nextInt(found.size()));
            this.water = pick[0];
            this.stand = pick[1];
         }

         if (this.water == null) {
            // none near: it will not look again for a couple of minutes
            mind.dryUntil = mind.age() + 2400L;
         }
      }

      @Override
      public void tick(PathfinderMob m, FaunaMind mind) {
         if (this.water == null || this.stand == null) {
            return;
         }

         Vec3 standAt = Vec3.atBottomCenterOf(this.stand);
         // (there: within its reach, head down; the game's paths end a step short)
         if (m.position().distanceToSqr(standAt) > 2.0 * 2.0) {
            if (m.getNavigation().isDone() || mind.age() % 20 == 0) {
               if (!go(m, standAt, AnimalMinds.pace(m)) && mind.age() % 200 == 0) {
                  // cannot get there
                  mind.dryUntil = mind.age() + 1200L;
               }
            }

            return;
         }

         m.getNavigation().stop();
         Vec3 at = Vec3.atCenterOf(this.water);
         m.getLookControl().setLookAt(at.x, this.water.getY() + 0.8, at.z, 10.0F, 90.0F);
         mind.drink();
         if (mind.age() % 20 == 0 && m.level() instanceof ServerLevel level) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, at.x, this.water.getY() + 0.95, at.z, 4, 0.2, 0.0, 0.2, 0.0);
            if (mind.age() % 40 == 0) {
               m.playSound(net.minecraft.sounds.SoundEvents.GENERIC_DRINK.value(), 0.25F, 0.8F + m.getRandom().nextFloat() * 0.3F);
            }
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

         // (a herd on the move, bound somewhere by the World Engine, does not idle: it walks on, and soon)
         Vec3 bound = mind.bound();
         if (mind.age() < this.next || !m.getNavigation().isDone() || bound == null && m.getNoActionTime() >= 100) {
            return;
         }

         float energy = mind.trait(Trait.ENERGY);
         this.next = mind.age() + (bound != null ? 10L + m.getRandom().nextInt(20) : (long)((80 + m.getRandom().nextInt(200)) / (0.5F + energy)));
         Vec3 p;
         LivingEntity leader = herding ? leader(m, mind) : null;
         if (bound != null) {
            // on the move: straight on towards where its herd is bound, a stretch at a time, at a walk; pulled back towards
            // the herd if it has strayed from it (so they go together)
            Vec3 way = bound.subtract(m.position()).multiply(1.0, 0.0, 1.0);
            Vec3 aim = m.position().add(way.normalize().scale(Math.min(16.0, way.length())));
            if (centre != null && aim.distanceTo(centre) > mind.flockRadius()) {
               aim = aim.add(centre.subtract(aim).multiply(1.0, 0.0, 1.0).scale(0.5));
            }

            double pace = Math.max(1.0, AnimalMinds.pace(m));
            if (!go(m, aim, pace)) {
               go(m, LandRandomPos.getPosTowards(m, 16, 6, aim), pace);
            }

            return;
         } else if (leader != null) {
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

package com.wildminds.liveengine.anim.core.axial;

import java.util.function.UnaryOperator;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.math.Vec3;

public final class AxialChain {
   private static final double REST_SPEED = 0.01;
   private static final double EDGE_RATE = 0.25;
   private final int bones;
   private final int total;
   private final Vec3[] q;
   private final Vec3[] qPrev;
   private final Vec3[] offset;
   private final Vec3[] prevOffset;
   private final Vec3[] targetDir;
   private final Vec3[] lastDir;
   private final Vec3[] clipDir;
   private final Vec3[] coneDir;
   private final double[] support;
   private final boolean[] contact;
   private final Vec3[] pushed;
   private final double[] slide;
   private final double[] radius;
   private final Vec3[] worldFinal;
   private final Vec3[] worldBefore;
   private final double[] motion;
   private final int[] restTicks;
   private double flail = (System.identityHashCode(this) & 1023) * 0.006135923151542565;
   private final boolean[] asleep;
   private final double[] prevSupport;
   private final double[] knownSupport;
   private final double[] twist;
   private final double[] twistPrev;
   private final double[] twistDrawnPrev;
   private final double[] twistInput;
   private final double[] held;
   private final double[] heldPrev;
   private final double[] edge;
   private final boolean[] blocked;
   private Vec3 rootPrev;
   private double flowShare;
   private double flowStiffness;
   private boolean headHeld;
   private boolean primed;
   private int reprimes;
   private double lastReprime;
   private int spanTicks = 1;
   private boolean missed;
   private boolean settleTouched;
   private boolean settleBlocked;
   private double capWorldNow;
   private final int[] branch;
   private double bestAngle;
   private double upBias;
   private double worldEdge;
   private final double[] ringCos = new double[13];
   private final double[] ringSin = new double[13];
   private static final int AZIMUTH_HALVINGS = 4;
   private static final int AZIMUTHS = 16;
   private static final int RINGS = 12;
   private static final int BISECTIONS = 6;

   static Vec3 airDrag(Vec3 velocity, Vec3 segment, AxialChain.Air air) {
      Vec3 axis = unit(segment);
      if (axis == null) {
         return velocity;
      } else {
         Vec3 along = axis.scale(velocity.dot(axis));
         Vec3 across = velocity.subtract(along);
         return along.scale(1.0 / (1.0 + air.along() * along.length())).add(across.scale(1.0 / (1.0 + air.across() * across.length())));
      }
   }

   static Vec3 waterDrag(Vec3 velocity, Vec3 segment, AxialChain.Water water, double submerged) {
      Vec3 axis = unit(segment);
      if (axis != null && !(submerged <= 0.0)) {
         Vec3 along = axis.scale(velocity.dot(axis));
         Vec3 across = velocity.subtract(along);
         return along.scale(1.0 - water.dragAlong() * submerged).add(across.scale(1.0 - water.dragAcross() * submerged));
      } else {
         return velocity;
      }
   }

   public AxialChain(int bones) {
      this.bones = bones;
      this.total = bones + 1;
      this.q = new Vec3[this.total];
      this.qPrev = new Vec3[this.total];
      this.offset = new Vec3[this.total];
      this.prevOffset = new Vec3[this.total];
      this.targetDir = new Vec3[this.total];
      this.lastDir = new Vec3[this.total];
      this.clipDir = new Vec3[this.total];
      this.coneDir = new Vec3[this.total];
      this.support = new double[this.total];
      this.contact = new boolean[this.total];
      this.pushed = new Vec3[this.total];
      this.slide = new double[this.total];
      this.radius = new double[this.total];
      this.worldFinal = new Vec3[this.total];
      this.worldBefore = new Vec3[this.total];
      this.motion = new double[this.total];
      this.restTicks = new int[this.total];
      this.asleep = new boolean[this.total];
      this.prevSupport = new double[this.total];
      this.knownSupport = new double[this.total];
      this.branch = new int[this.total];
      this.twist = new double[this.total];
      this.twistPrev = new double[this.total];
      this.twistDrawnPrev = new double[this.total];
      this.twistInput = new double[this.total];
      this.held = new double[this.total];
      this.heldPrev = new double[this.total];
      this.edge = new double[this.total];
      this.blocked = new boolean[this.total];

      for (int i = 0; i < this.total; i++) {
         this.q[i] = Vec3.ZERO;
         this.qPrev[i] = Vec3.ZERO;
         this.offset[i] = Vec3.ZERO;
         this.prevOffset[i] = Vec3.ZERO;
         this.support[i] = Double.NaN;
         this.prevSupport[i] = Double.NaN;
         this.knownSupport[i] = Double.NaN;
         this.pushed[i] = Vec3.ZERO;
      }
   }

   public int count() {
      return this.bones;
   }

   public int total() {
      return this.total;
   }

   public void reset(Vec3[] worldTargets, AxialChain.Params params) {
      Vec3[] t = this.frameTargets(worldTargets, params);

      for (int i = 0; i < this.total; i++) {
         this.q[i] = t[i];
         this.qPrev[i] = t[i];
         this.offset[i] = Vec3.ZERO;
         this.prevOffset[i] = Vec3.ZERO;
         this.targetDir[i] = i == 0 ? null : unit(t[i].subtract(t[i - 1]));
         this.lastDir[i] = this.targetDir[i];
         this.clipDir[i] = this.targetDir[i];
         this.coneDir[i] = this.targetDir[i];
         this.support[i] = Double.NaN;
         this.contact[i] = false;
         this.pushed[i] = Vec3.ZERO;
         this.slide[i] = 0.0;
         this.worldFinal[i] = null;
         this.worldBefore[i] = null;
         this.motion[i] = 0.0;
         this.restTicks[i] = 0;
         this.asleep[i] = false;
         this.prevSupport[i] = Double.NaN;
         this.knownSupport[i] = Double.NaN;
         this.twist[i] = 0.0;
         this.twistPrev[i] = 0.0;
         this.twistDrawnPrev[i] = 0.0;
         this.twistInput[i] = 0.0;
         this.held[i] = 0.0;
         this.heldPrev[i] = 0.0;
         this.edge[i] = 0.0;
         this.blocked[i] = false;
      }

      this.rootPrev = worldTargets[0];
      this.flowShare = 0.0;
      this.flowStiffness = 0.0;
      this.headHeld = false;
      this.primed = true;
   }

   public void ride(UnaryOperator<Vec3> ground) {
      if (this.rootPrev != null) {
         Vec3 root = ground.apply(this.rootPrev);

         for (int i = 0; i < this.total; i++) {
            if (this.worldFinal[i] != null) {
               Vec3 moved = ground.apply(this.worldFinal[i]);
               double rise = moved.y - this.worldFinal[i].y;
               this.support[i] = this.support[i] + rise;
               this.knownSupport[i] = this.knownSupport[i] + rise;
               this.worldFinal[i] = moved;
            }

            if (this.worldBefore[i] != null) {
               this.worldBefore[i] = ground.apply(this.worldBefore[i]);
            }

            this.q[i] = this.turned(ground, root, this.q[i]);
            this.qPrev[i] = this.turned(ground, root, this.qPrev[i]);
            this.offset[i] = this.turned(ground, root, this.offset[i]);
            this.prevOffset[i] = this.turned(ground, root, this.prevOffset[i]);
            if (this.lastDir[i] != null) {
               this.lastDir[i] = this.turned(ground, root, this.lastDir[i]);
            }
         }

         this.rootPrev = root;
      }
   }

   private Vec3 turned(UnaryOperator<Vec3> ground, Vec3 root, Vec3 v) {
      return ground.apply(this.rootPrev.add(v)).subtract(root);
   }

   public int reprimes() {
      return this.reprimes;
   }

   public double lastReprime() {
      return this.lastReprime;
   }

   public boolean primed() {
      return this.primed;
   }

   public void spans(int ticks, boolean missedSteps) {
      this.spanTicks = Math.max(1, ticks);
      this.missed = missedSteps;
   }

   public void step(Vec3[] worldTargets, double[] worldSupport, AxialChain.World world, AxialChain.Params params, double muscle) {
      this.step(worldTargets, null, worldSupport, world, params, muscle, 0.0, null, null, null, null);
   }

   public void step(
      Vec3[] worldTargets,
      Vec3[] carriedTargets,
      double[] worldSupport,
      AxialChain.World world,
      AxialChain.Params params,
      double muscle,
      double airspeedShare,
      double[] radii,
      AxialChain.Water water,
      AxialChain.Fluid fluid,
      double[] twistTurn
   ) {
      this.step(worldTargets, carriedTargets, worldSupport, world, params, muscle, airspeedShare, radii, water, fluid, twistTurn, null);
   }

   public void step(
      Vec3[] worldTargets,
      Vec3[] carriedTargets,
      double[] worldSupport,
      AxialChain.World world,
      AxialChain.Params params,
      double muscle,
      double airspeedShare,
      double[] radii,
      AxialChain.Water water,
      AxialChain.Fluid fluid,
      double[] twistTurn,
      AxialChain.Air air
   ) {
      this.step(worldTargets, carriedTargets, worldSupport, world, params, muscle, airspeedShare, radii, water, fluid, twistTurn, air, null);
   }

   public void step(
      Vec3[] worldTargets,
      Vec3[] carriedTargets,
      double[] worldSupport,
      AxialChain.World world,
      AxialChain.Params params,
      double muscle,
      double airspeedShare,
      double[] radii,
      AxialChain.Water water,
      AxialChain.Fluid fluid,
      double[] twistTurn,
      AxialChain.Air air,
      AxialChain.Breeze breeze
   ) {
      Vec3 root = worldTargets[0];
      boolean missed = this.missed;
      this.missed = false;
      if (!this.primed || this.rootPrev == null || missed || root.distanceTo(this.rootPrev) > 6.0 * this.spanTicks) {
         this.lastReprime = this.primed && this.rootPrev != null ? root.distanceTo(this.rootPrev) : -1.0;
         this.reprimes++;
         this.reset(worldTargets, params);
         carriedTargets = null;
         twistTurn = null;
      }

      Vec3 dRoot = root.subtract(this.rootPrev);
      this.rootPrev = root;

      for (int i = 0; i < this.total; i++) {
         this.radius[i] = radii != null && i < radii.length && !Double.isNaN(radii[i]) ? radii[i] : params.radiusAt(i);
         this.prevSupport[i] = this.support[i];
         this.support[i] = worldSupport[i];
      }

      this.flowShare = this.flowShare + ((water != null ? 0.0 : airspeedShare) - this.flowShare) * 0.3;
      double share = Math.min(1.0, Math.max(0.0, this.flowShare));
      double flow = params.flowStiffness() * share;
      this.flowStiffness = flow;
      double gravity = 0.08 * (1.0 - share) * params.weight();
      Vec3[] t = this.frameTargets(worldTargets, params);
      Vec3[] carried = carriedTargets == null ? t : this.frameTargets(carriedTargets, params);
      double keep = 1.0 - params.damping();
      int head = this.bones - 1;
      boolean headLed = params.headLed() && this.bones >= 2;
      this.upBias = headLed ? 0.5 : 0.0;
      this.headHeld = false;
      this.q[0] = Vec3.ZERO;
      this.qPrev[0] = Vec3.ZERO;
      this.contact[0] = false;
      this.asleep[0] = false;
      double turnMax = Math.toRadians(40.0);
      AxialChain.Breeze blow = breeze != null && fluid == null ? breeze : null;
      double blowSpeed = blow == null ? 0.0 : Math.sqrt(blow.air().x * blow.air().x + blow.air().z * blow.air().z);
      if (blow != null) {
         this.flail = this.flail + blow.rate() * blowSpeed;
      }

      Quaterniond swing = new Quaterniond();
      Vec3 parentCur = Vec3.ZERO;

      for (int j = 1; j < this.total; j++) {
         boolean touchedLast = this.contact[j];
         this.contact[j] = false;
         this.asleep[j] = false;
         double k = Math.min(1.0, params.stiffnessAt(j) * muscle + flow);
         double cap = Math.toRadians(Math.max(0.0, params.bendAt(j)));
         double capMax = Math.toRadians(params.coneAt(j));
         double rest = t[j].distanceTo(t[j - 1]);
         Vec3 authored = unit(t[j].subtract(t[j - 1]));
         Vec3 parent = this.q[j - 1];
         if (headLed && j == head && k >= 1.0) {
            this.headHeld = true;
         }

         double submerged = fluid != null && water != null ? fluid.submerged(root.add(this.q[j]), this.radius[j]) : 0.0;
         Vec3 clip = t[j].subtract(carried[j]);
         if (submerged > 0.0) {
            clip = clip.scale(1.0 - (1.0 - water.followAt(j)) * submerged);
         }

         Vec3 cur = this.q[j].add(clip);
         Vec3 prev = this.qPrev[j].add(clip);
         Vec3 dirStart = unit(cur.subtract(parentCur));
         parentCur = cur;
         Vec3 bendDir = authored == null ? null : rotate(swing, authored);
         Vec3 target = authored == null ? null : (headLed ? authored : bendDir);
         this.clipDir[j] = authored;
         this.coneDir[j] = bendDir;
         double r = this.radius[j];
         Vec3 p;
         if (this.sleeps(j, clip, parent, root, bendDir, capMax)) {
            this.asleep[j] = true;
            this.contact[j] = true;
            this.branch[j] = 7;
            Vec3 heldAt = this.worldFinal[j].subtract(root);
            Vec3 d = unit(heldAt.subtract(parent));
            p = d == null ? heldAt : parent.add(d.scale(rest));
            this.pushed[j] = Vec3.ZERO;
         } else {
            Vec3 velocity = cur.subtract(prev).scale(1.0 - (1.0 - keep) * (1.0 - submerged));
            double weight = gravity;
            if (air != null && fluid == null) {
               velocity = airDrag(velocity.add(dRoot), cur.subtract(parent), air).subtract(dRoot);
            }

            double loose = 1.0 - this.held[j];
            if (blow != null && loose > 0.001) {
               velocity = velocity.add(this.blown(blow, blowSpeed, j).scale(loose));
            }

            if (fluid != null && water != null) {
               velocity = waterDrag(velocity.add(dRoot), cur.subtract(parent), water, submerged).subtract(dRoot);
               weight = 0.08 * (1.0 - water.buoyancy() * submerged) * params.weight();
            }

            double speed = velocity.length();
            if (speed > 0.6) {
               velocity = velocity.scale(0.6 / speed);
            }

            Vec3 next = cur.add(velocity).add(0.0, -weight * (1.0 - k), 0.0);
            Vec3 dir = unit(next.subtract(parent));
            if (dir == null) {
               dir = target != null ? target : new Vec3(0.0, -1.0, 0.0);
            }

            if (target != null) {
               double angle = angleBetween(dir, target);
               if (k > 0.0 && angle > 1.0E-9) {
                  dir = rotateToward(dir, target, angle * k);
                  angle = angleBetween(dir, target);
               }

               double kept = hard(angle, cap);
               if (angle > kept) {
                  dir = rotateToward(dir, target, angle - kept);
               }
            }

            Vec3 was = this.worldFinal[j] == null ? null : unit(cur.subtract(dRoot).subtract(parent));
            double capWorld = Math.toRadians(params.worldConeAt(j));
            this.edge[j] = Math.max(capMax, this.edge[j] + ((this.blocked[j] ? capWorld : capMax) - this.edge[j]) * 0.25);
            if (was != null && bendDir != null) {
               double off = angleBetween(was, bendDir);
               double kept = hard(off, this.edge[j]);
               if (off > kept) {
                  was = rotateToward(was, bendDir, off - kept);
               }
            }

            this.worldEdge = this.blocked[j] ? capWorld : capMax;
            this.capWorldNow = capWorld;
            Vec3 d = this.settle(j, parent, dir, was, touchedLast, this.lastDir[j], target, cap, bendDir, capMax, rest, r, root, world);
            if (dirStart != null && angleBetween(dirStart, d) > turnMax) {
               d = rotateToward(dirStart, d, turnMax);
            }

            if (bendDir != null) {
               double anglex = angleBetween(d, bendDir);
               double kept = hard(anglex, this.settleBlocked ? capWorld : this.edge[j]);
               if (anglex > kept) {
                  Vec3 clamped = rotateToward(d, bendDir, anglex - kept);
                  if (this.under(j, parent, clamped, rest, r, root) > 0.01 && this.under(j, parent, d, rest, r, root) <= 0.01) {
                     Vec3 lying = this.floored(j, parent, clamped, bendDir, capMax, rest, r, root);
                     if (lying != null && this.under(j, parent, lying, rest, r, root) <= 0.01) {
                        clamped = lying;
                     }
                  }

                  d = clamped;
               }
            }

            p = parent.add(d.scale(rest));
            this.contact[j] = this.settleTouched;
            this.blocked[j] = this.settleBlocked;
            this.pushed[j] = this.settleTouched ? p.subtract(parent.add(dir.scale(rest))) : Vec3.ZERO;
         }

         this.q[j] = p;
         this.qPrev[j] = cur;
         this.targetDir[j] = target;
         Vec3 ended = unit(p.subtract(parent));
         if (ended != null) {
            this.lastDir[j] = ended;
            if (bendDir != null) {
               swing = new Quaterniond().rotationTo(bendDir.x, bendDir.y, bendDir.z, ended.x, ended.y, ended.z).mul(swing);
            }
         }

         this.stepTwist(j, params, keep, twistTurn == null ? 0.0 : twistTurn[j]);
      }

      double mu = params.friction();

      for (int j = 1; j < this.total; j++) {
         this.slide[j] = 0.0;
         if (this.asleep[j]) {
            this.qPrev[j] = this.q[j].add(dRoot);
         } else {
            Vec3 w = this.q[j].subtract(this.qPrev[j]).add(dRoot);
            if (!this.contact[j]) {
               Vec3 n = unit(this.pushed[j - 1]);
               if (n != null) {
                  this.qPrev[j] = this.q[j].add(dRoot).subtract(w.subtract(n.scale(w.dot(n))));
               }
            } else {
               Vec3 n = unit(this.pushed[j]);
               if (n != null) {
                  w = w.subtract(n.scale(w.dot(n)));
               }

               Vec3 kept = new Vec3(w.x * (1.0 - mu), w.y, w.z * (1.0 - mu));
               this.slide[j] = Math.hypot(kept.x, kept.z);
               this.qPrev[j] = this.q[j].add(dRoot).subtract(kept);
            }
         }
      }

      for (int i = 0; i < this.total; i++) {
         this.prevOffset[i] = this.offset[i];
         this.offset[i] = this.q[i].subtract(t[i]);
         Vec3 w = this.q[i].add(root);
         this.motion[i] = this.worldFinal[i] == null ? Double.POSITIVE_INFINITY : w.distanceTo(this.worldFinal[i]);
         this.restTicks[i] = i > 0 && this.contact[i] && this.motion[i] < 0.002 ? this.restTicks[i] + 1 : 0;
         this.worldBefore[i] = this.worldFinal[i] == null ? w : this.worldFinal[i];
         this.worldFinal[i] = w;
         this.heldPrev[i] = this.held[i];
         this.held[i] = this.held[i] + ((this.contact[i] ? 1.0 : 0.0) - this.held[i]) * 0.5;
      }
   }

   private void stepTwist(int j, AxialChain.Params params, double keep, double turn) {
      double carry = j > 1 ? this.twist[j - 1] : 0.0;
      double now = this.twist[j];
      double momentum = now - this.twistPrev[j] + this.twistInput[j];
      if (this.contact[j]) {
         momentum *= 1.0 - params.friction();
      }

      double next = now + momentum * keep - turn;
      double k = Math.max(0.0, Math.min(1.0, params.twistStiffnessAt(j)));
      next += k * (carry - next);
      double limit = Math.toRadians(params.twistLimitAt(j));
      next = carry + Math.max(-limit, Math.min(limit, next - carry));
      this.twistDrawnPrev[j] = this.twist[j];
      this.twistPrev[j] = now;
      this.twist[j] = next;
      this.twistInput[j] = turn;
   }

   private Vec3 settle(
      int j,
      Vec3 parent,
      Vec3 want,
      Vec3 was,
      boolean touchedLast,
      Vec3 held,
      Vec3 target,
      double cap,
      Vec3 clip,
      double capMax,
      double rest,
      double r,
      Vec3 root,
      AxialChain.World world
   ) {
      this.settleTouched = false;
      this.settleBlocked = false;
      world.reach(parent.add(root), rest + r, j);
      double slop = 0.01;
      double wantWorld = world.depth(parent.add(want.scale(rest)).add(root), r, j);
      boolean wantClear = this.withSupport(j, parent, want, wantWorld, rest, r, root) <= slop && !crosses(j, parent, want, rest, root, world);
      boolean bound = touchedLast && was != null;
      this.branch[j] = 0;
      if (!wantClear || bound && !(angleBetween(was, want) <= cap)) {
         this.settleTouched = true;
         if (!wantClear && this.capWorldNow > capMax + 1.0E-9) {
            Vec3 push = world.apply(parent.add(want.scale(rest)).add(root), r);
            if (push.horizontalDistance() > Math.max(slop, Math.abs(push.y))) {
               this.settleBlocked = true;
               this.worldEdge = this.capWorldNow;
            }
         }

         if (was == null) {
            this.branch[j] = 6;
            Vec3 best = this.nearestInCones(j, parent, want, target, cap, clip, capMax, rest, r, root, world);
            return best != null ? best : want;
         } else {
            double wasWorld = world.depth(parent.add(was.scale(rest)).add(root), r, j);
            double wasDepth = this.withSupport(j, parent, was, wasWorld, rest, r, root);
            boolean wasCrosses = crosses(j, parent, was, rest, root, world);
            if (!wasCrosses && !(wasDepth > slop)) {
               double keep = Math.toRadians(3.0);
               double drift = angleBetween(was, want);
               double hold = keep;
               boolean resting = !wantClear && (wasDepth >= -slop || bound);
               boolean ground = resting
                  && wantWorld <= slop
                  && wasWorld <= slop
                  && (target == null || angleBetween(was, target) > cap + 1.0E-9 || drift > keep || wasDepth < -slop)
                  && !crosses(j, parent, want, rest, root, world);
               boolean overCap = ground && target != null && angleBetween(was, target) > cap + 1.0E-9;
               if (!wantClear && wasDepth >= -slop) {
                  if (!Double.isNaN(this.support[j])) {
                     double under = this.support[j] - root.y + r - parent.add(want.scale(rest)).y;
                     hold = Math.max(keep, keep + under / rest);
                  }

                  if (drift <= hold && !overCap) {
                     this.branch[j] = 1;
                     return was;
                  }
               }

               Vec3 best = wantClear ? want : this.nearestInCones(j, parent, want, target, cap, clip, capMax, rest, r, root, world);
               if (best == null) {
                  this.branch[j] = 1;
                  if (wasDepth >= -slop) {
                     return was;
                  } else {
                     this.branch[j] = 5;
                     return this.jammed(j, parent, want, was, held, clip, capMax, rest, r, root, world);
                  }
               } else {
                  double toBest = angleBetween(was, best);
                  boolean touching = wasDepth >= -slop;
                  this.branch[j] = 1;
                  if (resting) {
                     hold = Math.max(hold, this.bestAngle + keep);
                     if (touching && drift <= hold && !overCap) {
                        return was;
                     }

                     if (ground) {
                        Vec3 slid = this.slid(
                           j,
                           parent,
                           was,
                           best,
                           Math.min(Math.max(0.0, drift - hold), bound ? cap : Math.PI),
                           target,
                           cap,
                           clip,
                           capMax,
                           rest,
                           r,
                           root,
                           world,
                           touching
                        );
                        if (slid != null) {
                           this.branch[j] = 8;
                           return slid;
                        }
                     }
                  }

                  this.branch[j] = 3;
                  if (bound && !(toBest <= cap)) {
                     this.branch[j] = touching ? 1 : 3;
                     return touching ? was : best;
                  } else {
                     return best;
                  }
               }
            } else {
               this.branch[j] = 2;
               Vec3 out = this.nearestInCones(j, parent, was, target, cap, clip, capMax, rest, r, root, world);
               if (out == null || bound && !(angleBetween(was, out) <= cap)) {
                  Vec3 toward = out == null ? null : rotateToward(was, out, cap);
                  if (toward != null && this.under(j, parent, toward, rest, r, root) <= slop) {
                     this.branch[j] = 4;
                     return toward;
                  } else {
                     this.branch[j] = 5;
                     return this.jammed(j, parent, want, was, held, clip, capMax, rest, r, root, world);
                  }
               } else {
                  return out;
               }
            }
         }
      } else {
         return want;
      }
   }

   private Vec3 slid(
      int j,
      Vec3 parent,
      Vec3 was,
      Vec3 best,
      double s,
      Vec3 target,
      double cap,
      Vec3 clip,
      double capMax,
      double rest,
      double r,
      Vec3 root,
      AxialChain.World world,
      boolean touching
   ) {
      if (s >= angleBetween(was, best)) {
         return best;
      } else {
         Vec3 d = rotateToward(was, best, s);
         double limit = target == null ? Math.PI : Math.max(cap, angleBetween(best, target));
         if (target != null && angleBetween(d, target) > limit) {
            d = rotateToward(d, target, angleBetween(d, target) - limit);
         }

         Vec3 lying = target == null ? this.floored(j, parent, d, clip, capMax, rest, r, root) : this.floored(j, parent, d, target, limit, rest, r, root);
         if (lying != null && this.clearWay(j, parent, lying, target, limit, clip, capMax, rest, r, root, world)) {
            return lying;
         } else {
            return touching && this.clearWay(j, parent, d, target, limit, clip, capMax, rest, r, root, world) ? d : null;
         }
      }
   }

   private boolean clearWay(
      int j, Vec3 parent, Vec3 d, Vec3 target, double limit, Vec3 clip, double capMax, double rest, double r, Vec3 root, AxialChain.World world
   ) {
      if (target != null && angleBetween(d, target) > limit + 1.0E-9) {
         return false;
      } else {
         return clip != null && angleBetween(d, clip) > capMax + 1.0E-9
            ? false
            : this.depth(j, parent, d, rest, r, root, world) <= 0.01 && !crosses(j, parent, d, rest, root, world);
      }
   }

   private double withSupport(int j, Vec3 parent, Vec3 d, double worldDepth, double rest, double r, Vec3 root) {
      return Double.isNaN(this.support[j]) ? worldDepth : Math.max(worldDepth, this.support[j] - root.y + r - parent.add(d.scale(rest)).y);
   }

   public int branch(int i) {
      return this.branch[i];
   }

   private Vec3 nearestInCones(
      int j, Vec3 parent, Vec3 from, Vec3 target, double cap, Vec3 bend, double capMax, double rest, double r, Vec3 root, AxialChain.World world
   ) {
      Vec3 best = this.nearest(j, parent, from, target, cap, null, 0.0, rest, r, root, world);
      if (best == null && bend != null) {
         best = this.nearest(j, parent, from, bend, capMax, null, 0.0, rest, r, root, world);
      }

      if (best == null && bend != null && this.worldEdge > capMax + 1.0E-9) {
         best = this.nearest(j, parent, from, bend, this.worldEdge, null, 0.0, rest, r, root, world);
      }

      return best;
   }

   private Vec3 jammed(int j, Vec3 parent, Vec3 want, Vec3 was, Vec3 held, Vec3 target, double cap, double rest, double r, Vec3 root, AxialChain.World world) {
      Vec3[] candidates = new Vec3[]{
         held,
         was,
         held == null ? null : this.floored(j, parent, held, target, cap, rest, r, root),
         want,
         this.floored(j, parent, want, target, cap, rest, r, root)
      };
      double slop = 0.01;

      for (int pass = 0; pass < 2; pass++) {
         boolean crossingToo = pass == 1;
         if (held != null && (crossingToo || !crosses(j, parent, held, rest, root, world)) && this.under(j, parent, held, rest, r, root) <= slop) {
            this.branch[j] = 50 + pass * 10;
            return held;
         }

         Vec3 pick = this.pickShallowest(j, parent, candidates, crossingToo, rest, r, root, world);
         if (pick != null) {
            for (int c = 0; c < candidates.length; c++) {
               if (candidates[c] == pick) {
                  this.branch[j] = 51 + c + pass * 10;
               }
            }

            return pick;
         }
      }

      this.branch[j] = 59;
      Vec3 pick = null;
      double least = Double.POSITIVE_INFINITY;

      for (Vec3 cx : candidates) {
         if (cx != null) {
            double u = Math.max(0.0, this.under(j, parent, cx, rest, r, root));
            if (pick == null || u < least - slop) {
               pick = cx;
               least = u;
            }
         }
      }

      return pick != null ? pick : want;
   }

   private Vec3 pickShallowest(int j, Vec3 parent, Vec3[] candidates, boolean crossingToo, double rest, double r, Vec3 root, AxialChain.World world) {
      double slop = 0.01;
      boolean anyAbove = false;

      for (Vec3 c : candidates) {
         if (c != null && this.under(j, parent, c, rest, r, root) <= slop) {
            anyAbove = true;
         }
      }

      Vec3 pick = null;
      double pickDepth = Double.POSITIVE_INFINITY;

      for (Vec3 cx : candidates) {
         if (cx != null) {
            boolean crossing = crosses(j, parent, cx, rest, root, world);
            if ((!crossing || crossingToo) && (!anyAbove || !(this.under(j, parent, cx, rest, r, root) > slop))) {
               double d = this.depth(j, parent, cx, rest, r, root, world);
               if ((!crossing || !(d <= slop)) && (pick == null || d < pickDepth - slop)) {
                  pick = cx;
                  pickDepth = d;
               }
            }
         }
      }

      return pick;
   }

   private Vec3 floored(int j, Vec3 parent, Vec3 want, Vec3 target, double cap, double rest, double r, Vec3 root) {
      double floor = this.floorFor(j);
      if (Double.isNaN(floor)) {
         return null;
      } else {
         double drop = parent.y - (floor - root.y + r);
         if (!(drop < 0.0) && !(drop > rest)) {
            Vec3 level = unit(new Vec3(want.x, 0.0, want.z));
            if (level == null) {
               return null;
            } else {
               double pitch = Math.asin(drop / rest);
               Vec3 d = level.scale(Math.cos(pitch)).add(0.0, -Math.sin(pitch), 0.0);
               if (target != null && angleBetween(d, target) > cap) {
                  d = rotateToward(d, target, angleBetween(d, target) - cap);
               }

               return d;
            }
         } else {
            return null;
         }
      }
   }

   private double under(int j, Vec3 parent, Vec3 d, double rest, double r, Vec3 root) {
      double floor = this.floorFor(j);
      return Double.isNaN(floor) ? Double.NEGATIVE_INFINITY : floor - root.y + r - parent.add(d.scale(rest)).y;
   }

   private double floorFor(int j) {
      if (!Double.isNaN(this.support[j])) {
         return this.support[j];
      } else if (!Double.isNaN(this.knownSupport[j])) {
         return this.knownSupport[j];
      } else {
         for (int step = 1; step < this.total; step++) {
            for (int k : new int[]{j - step, j + step}) {
               if (k >= 1 && k < this.total) {
                  if (!Double.isNaN(this.support[k])) {
                     return this.support[k];
                  }

                  if (!Double.isNaN(this.knownSupport[k])) {
                     return this.knownSupport[k];
                  }
               }
            }
         }

         return Double.NaN;
      }
   }

   private Vec3 nearest(
      int j, Vec3 parent, Vec3 from, Vec3 target, double cap, Vec3 axis2, double cap2, double rest, double r, Vec3 root, AxialChain.World world
   ) {
      Vec3 e1 = unit(from.cross(new Vec3(0.0, 1.0, 0.0)));
      if (e1 == null) {
         e1 = unit(from.cross(new Vec3(1.0, 0.0, 0.0)));
      }

      Vec3 e2 = from.cross(e1);
      double span = target == null ? Math.PI : Math.min(Math.PI, angleBetween(from, target) + cap);

      for (int ring = 1; ring <= 12; ring++) {
         double a = span * ring / 12.0;
         this.ringCos[ring] = Math.cos(a);
         this.ringSin[ring] = Math.sin(a);
      }

      double bestPhi = Double.NaN;
      this.bestAngle = Double.POSITIVE_INFINITY;
      double bestRank = Double.POSITIVE_INFINITY;
      int bestAz = 16;
      int first = 0;
      Vec3 hint = this.lastDir[j];
      if (hint != null) {
         double u = hint.dot(e1);
         double v = hint.dot(e2);
         if (u * u + v * v > 1.0E-12) {
            first = Math.floorMod((int)Math.round(Math.atan2(v, u) * 16.0 / (Math.PI * 2)), 16);
         }
      }

      for (int n = 0; n < 16; n++) {
         int az = n == 0 ? first : (n <= first ? n - 1 : n);
         double phi = (Math.PI * 2) * az / 16.0;
         boolean before = az < bestAz;
         double a = this.clearAlong(
            j, parent, from, e1, e2, phi, span, target, cap, axis2, cap2, rest, r, root, world, bestRank, this.rankFactor(e1, e2, phi), before
         );
         double rank = this.rank(a, e1, e2, phi);
         if (rank < bestRank || before && rank == bestRank && !Double.isInfinite(rank)) {
            bestRank = rank;
            this.bestAngle = a;
            bestPhi = phi;
            bestAz = az;
         }
      }

      if (Double.isNaN(bestPhi)) {
         return null;
      } else {
         double step = Math.PI / 16;

         for (int i = 0; i < 4; i++) {
            for (double phi : new double[]{bestPhi - step, bestPhi + step}) {
               double a = this.clearAlong(
                  j, parent, from, e1, e2, phi, span, target, cap, axis2, cap2, rest, r, root, world, bestRank, this.rankFactor(e1, e2, phi), false
               );
               double rank = this.rank(a, e1, e2, phi);
               if (rank < bestRank) {
                  bestRank = rank;
                  this.bestAngle = a;
                  bestPhi = phi;
               }
            }

            step *= 0.5;
         }

         return arc(from, e1.scale(Math.cos(bestPhi)).add(e2.scale(Math.sin(bestPhi))), this.bestAngle);
      }
   }

   private double clearAlong(
      int j,
      Vec3 parent,
      Vec3 from,
      Vec3 e1,
      Vec3 e2,
      double phi,
      double span,
      Vec3 target,
      double cap,
      Vec3 axis2,
      double cap2,
      double rest,
      double r,
      Vec3 root,
      AxialChain.World world,
      double bound,
      double factor,
      boolean tieWins
   ) {
      Vec3 goal = e1.scale(Math.cos(phi)).add(e2.scale(Math.sin(phi)));
      double lo = 0.0;
      double hi = -1.0;
      if (lost(lo, factor, bound, tieWins)) {
         return Double.POSITIVE_INFINITY;
      } else {
         for (int ring = 1; ring <= 12; ring++) {
            double a = span * ring / 12.0;
            double c = this.ringCos[ring];
            double s = this.ringSin[ring];
            double dx = from.x * c + goal.x * s;
            double dy = from.y * c + goal.y * s;
            double dz = from.z * c + goal.z * s;
            if (target != null && angle(dx, dy, dz, target) > cap + 1.0E-9 || axis2 != null && angle(dx, dy, dz, axis2) > cap2 + 1.0E-9) {
               break;
            }

            if (!this.underSupport(j, parent, dy, rest, r, root) && this.clearAt(j, parent, new Vec3(dx, dy, dz), rest, r, root, world)) {
               hi = a;
               break;
            }

            lo = a;
            if (lost(a, factor, bound, tieWins)) {
               return Double.POSITIVE_INFINITY;
            }
         }

         if (hi < 0.0) {
            return Double.POSITIVE_INFINITY;
         } else {
            for (int i = 0; i < 6; i++) {
               double mid = 0.5 * (lo + hi);
               double cx = Math.cos(mid);
               double sx = Math.sin(mid);
               double dyx = from.y * cx + goal.y * sx;
               if (!this.underSupport(j, parent, dyx, rest, r, root) && this.clearAt(j, parent, arc(from, goal, mid), rest, r, root, world)) {
                  hi = mid;
               } else {
                  lo = mid;
                  if (lost(mid, factor, bound, tieWins)) {
                     return Double.POSITIVE_INFINITY;
                  }
               }
            }

            return hi;
         }
      }
   }

   private static boolean lost(double lo, double factor, double bound, boolean tieWins) {
      double least = lo * factor;
      return tieWins ? least > bound : least >= bound;
   }

   private boolean clearAt(int j, Vec3 parent, Vec3 d, double rest, double r, Vec3 root, AxialChain.World world) {
      Vec3 at = parent.add(d.scale(rest));
      return !Double.isNaN(this.support[j]) && this.support[j] - root.y + r - at.y > 0.0
         ? false
         : world.clear(at.add(root), r, j) && !crosses(j, parent, d, rest, root, world);
   }

   private static double angle(double dx, double dy, double dz, Vec3 b) {
      double c = Math.max(-1.0, Math.min(1.0, dx * b.x + dy * b.y + dz * b.z));
      return Math.acos(c);
   }

   private boolean underSupport(int j, Vec3 parent, double dy, double rest, double r, Vec3 root) {
      return !Double.isNaN(this.support[j]) && this.support[j] - root.y + r - (parent.y + dy * rest) > 0.0;
   }

   private static boolean crosses(int j, Vec3 parent, Vec3 d, double rest, Vec3 root, AxialChain.World world) {
      return world.crosses(parent.add(root), parent.add(d.scale(rest)).add(root), j);
   }

   private double depth(int j, Vec3 parent, Vec3 d, double rest, double r, Vec3 root, AxialChain.World world) {
      Vec3 at = parent.add(d.scale(rest));
      double deep = world.depth(at.add(root), r, j);
      if (!Double.isNaN(this.support[j])) {
         deep = Math.max(deep, this.support[j] - root.y + r - at.y);
      }

      return deep;
   }

   private double rank(double angle, Vec3 e1, Vec3 e2, double phi) {
      return this.upBias != 0.0 && !Double.isInfinite(angle) ? angle * this.rankFactor(e1, e2, phi) : angle;
   }

   private double rankFactor(Vec3 e1, Vec3 e2, double phi) {
      if (this.upBias == 0.0) {
         return 1.0;
      } else {
         double up = e1.y * Math.cos(phi) + e2.y * Math.sin(phi);
         return 1.0 - this.upBias * up;
      }
   }

   private static Vec3 arc(Vec3 a, Vec3 goal, double angle) {
      return a.scale(Math.cos(angle)).add(goal.scale(Math.sin(angle)));
   }

   private Vec3 blown(AxialChain.Breeze b, double speed, int j) {
      Vec3 wind = b.air();
      Vec3 push = wind.scale(b.grip());
      if (speed < 1.0E-9) {
         return push;
      } else {
         double phase = this.flail - j * b.lag();
         double swell = (Math.sin(phase) + 0.45 * Math.sin(phase * 2.3 + 1.7)) / 1.45;
         double flutter = (Math.sin(phase * 1.6 + 0.9) + 0.45 * Math.sin(phase * 3.1 + 2.3)) / 1.45;
         double grip = speed * b.grip();
         return push.scale(1.0 + b.swell() * swell)
            .add(-wind.z / speed * grip * b.side() * flutter, grip * b.up() * swell, wind.x / speed * grip * b.side() * flutter);
      }
   }

   private boolean sleeps(int j, Vec3 clip, Vec3 parent, Vec3 root, Vec3 clipDirection, double capMax) {
      if (this.restTicks[j] >= 10 && this.worldFinal[j] != null && this.worldFinal[j - 1] != null) {
         if (clipDirection != null) {
            Vec3 heldAt = unit(this.worldFinal[j].subtract(root).subtract(parent));
            if (heldAt != null && angleBetween(heldAt, clipDirection) > capMax) {
               return false;
            }
         }

         if (clip.length() >= 0.002) {
            return false;
         } else if (parent.add(root).distanceTo(this.worldFinal[j - 1]) >= 0.002) {
            return false;
         } else {
            double s = this.support[j];
            double was = this.prevSupport[j];
            return Double.isNaN(s) != Double.isNaN(was) ? false : Double.isNaN(s) || Math.abs(s - was) < 0.002;
         }
      } else {
         return false;
      }
   }

   private Vec3[] frameTargets(Vec3[] worldTargets, AxialChain.Params params) {
      Vec3 root = worldTargets[0];
      Vec3[] t = new Vec3[this.total];

      for (int i = 0; i < this.bones; i++) {
         t[i] = worldTargets[i].subtract(root);
      }

      if (worldTargets.length > this.bones) {
         t[this.bones] = worldTargets[this.bones].subtract(root);
         return t;
      } else {
         Vec3 dir = this.bones >= 2 ? t[this.bones - 1].subtract(t[this.bones - 2]) : new Vec3(0.0, 0.0, 1.0);
         double last = dir.length();
         double tip = params.tip() > 0.0 ? params.tip() : last;
         if (last < 1.0E-9) {
            dir = new Vec3(0.0, 0.0, 1.0);
            last = 1.0;
         }

         t[this.bones] = t[this.bones - 1].add(dir.scale(tip / last));
         return t;
      }
   }

   static double hard(double angle, double edge) {
      return edge > 0.0 ? Math.min(angle, edge) : 0.0;
   }

   static Vec3 unit(Vec3 v) {
      double l = v.length();
      return l < 1.0E-9 ? null : v.scale(1.0 / l);
   }

   static double angleBetween(Vec3 a, Vec3 b) {
      double c = Math.max(-1.0, Math.min(1.0, a.dot(b)));
      return Math.acos(c);
   }

   static Vec3 rotateToward(Vec3 a, Vec3 b, double angle) {
      if (angle <= 0.0) {
         return a;
      } else {
         Vec3 axis = a.cross(b);
         double l = axis.length();
         if (l < 1.0E-9) {
            if (a.dot(b) > 0.0) {
               return a;
            }

            axis = unit(a.cross(Math.abs(a.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)));
         } else {
            axis = axis.scale(1.0 / l);
         }

         return rotate(a, axis, angle);
      }
   }

   private static Vec3 rotate(Quaterniond q, Vec3 v) {
      Vector3d out = q.transform(new Vector3d(v.x, v.y, v.z));
      return new Vec3(out.x, out.y, out.z);
   }

   static Vec3 rotate(Vec3 v, Vec3 axis, double angle) {
      double c = Math.cos(angle);
      double s = Math.sin(angle);
      return v.scale(c).add(axis.cross(v).scale(s)).add(axis.scale(axis.dot(v) * (1.0 - c)));
   }

   public Vec3 offset(int i, float partialTick) {
      Vec3 p = this.prevOffset[i];
      Vec3 o = this.offset[i];
      return p.add(o.subtract(p).scale(partialTick));
   }

   public Vector3f offset(int i, float partialTick, Vector3f dest) {
      Vec3 p = this.prevOffset[i];
      Vec3 o = this.offset[i];
      return dest.set((float)(p.x + (o.x - p.x) * partialTick), (float)(p.y + (o.y - p.y) * partialTick), (float)(p.z + (o.z - p.z) * partialTick));
   }

   public Vec3 worldPoint(int i, float partialTick) {
      Vec3 a = this.worldBefore[i];
      Vec3 b = this.worldFinal[i];
      return a != null && b != null ? new Vec3(a.x + (b.x - a.x) * partialTick, a.y + (b.y - a.y) * partialTick, a.z + (b.z - a.z) * partialTick) : null;
   }

   public double held(int i, float partialTick) {
      return this.heldPrev[i] + (this.held[i] - this.heldPrev[i]) * partialTick;
   }

   public double twist(int j, float partialTick) {
      return this.twistDrawnPrev[j] + (this.twist[j] - this.twistDrawnPrev[j]) * partialTick;
   }

   public Vec3 worldPoint(int i) {
      return this.rootPrev == null ? this.q[i] : this.q[i].add(this.rootPrev);
   }

   public double support(int i) {
      return this.support[i];
   }

   public boolean contact(int i) {
      return this.contact[i];
   }

   public boolean asleep(int i) {
      return this.asleep[i];
   }

   public Vec3 pushed(int i) {
      return this.pushed[i];
   }

   public double motion(int i) {
      return Double.isInfinite(this.motion[i]) ? 0.0 : this.motion[i];
   }

   public boolean stuck(int i) {
      return this.contact[i] && this.slide[i] < 0.01;
   }

   public double radius(int i) {
      return this.radius[i];
   }

   public boolean anchored() {
      return this.headHeld;
   }

   public double flowStiffness() {
      return this.flowStiffness;
   }

   public double flowShare() {
      return this.flowShare;
   }

   public double baseDeviation() {
      return this.bones < 2 ? 0.0 : this.deviation(1);
   }

   public double worstBend() {
      double worst = 0.0;

      for (int j = 1; j < this.total; j++) {
         worst = Math.max(worst, this.deviation(j));
      }

      return worst;
   }

   public Vec3 point(int i) {
      return this.q[i];
   }

   public double deviationDegrees(int i) {
      return i < 1 ? 0.0 : this.deviation(i);
   }

   public double absoluteDeviationDegrees(int i) {
      if (i >= 1 && this.clipDir[i] != null) {
         Vec3 now = unit(this.q[i].subtract(this.q[i - 1]));
         return now == null ? 0.0 : Math.toDegrees(angleBetween(now, this.clipDir[i]));
      } else {
         return 0.0;
      }
   }

   public double edgeDegrees(int j, AxialChain.Params params) {
      return Math.max(params.coneAt(j), Math.toDegrees(this.edge[j]));
   }

   public void holdDrawn(Vec3[] posed, Vec3[] drawn, AxialChain.Params params) {
      Quaterniond swing = new Quaterniond();

      for (int j = 1; j < drawn.length && j < this.total; j++) {
         Vec3 authored = unit(posed[j].subtract(posed[j - 1]));
         Vec3 seg = drawn[j].subtract(drawn[j - 1]);
         Vec3 d = unit(seg);
         if (authored != null && d != null) {
            Vec3 bendDir = rotate(swing, authored);
            double edgeNow = Math.toRadians(this.edgeDegrees(j, params));
            double angle = angleBetween(d, bendDir);
            if (angle > edgeNow) {
               Vec3 kept = rotateToward(d, bendDir, angle - edgeNow);
               Vec3 shift = drawn[j - 1].add(kept.scale(seg.length())).subtract(drawn[j]);

               for (int i = j; i < drawn.length; i++) {
                  drawn[i] = drawn[i].add(shift);
               }

               d = kept;
            }

            swing = new Quaterniond().rotationTo(bendDir.x, bendDir.y, bendDir.z, d.x, d.y, d.z).mul(swing);
         }
      }
   }

   public double coneDeviationDegrees(int i) {
      if (i >= 1 && this.coneDir[i] != null) {
         Vec3 now = unit(this.q[i].subtract(this.q[i - 1]));
         return now == null ? 0.0 : Math.toDegrees(angleBetween(now, this.coneDir[i]));
      } else {
         return 0.0;
      }
   }

   public double worstConeExcess(AxialChain.Params params) {
      double worst = 0.0;

      for (int j = 1; j < this.total; j++) {
         worst = Math.max(worst, this.coneDeviationDegrees(j) - params.coneAt(j));
      }

      return worst;
   }

   private double deviation(int j) {
      Vec3 now = unit(this.q[j].subtract(this.q[j - 1]));
      return now != null && this.targetDir[j] != null ? Math.toDegrees(angleBetween(now, this.targetDir[j])) : 0.0;
   }

   public record Air(double along, double across) {
   }

   public record Breeze(Vec3 air, double grip, double swell, double side, double up, double rate, double lag) {
   }

   @FunctionalInterface
   public interface Fluid {
      double submerged(Vec3 var1, double var2);
   }

   public record Params(
      double damping,
      double[] stiffness,
      double[] bend,
      double[] cone,
      double[] radius,
      double asleepFactor,
      double friction,
      double flowStiffness,
      double flowSpeed,
      double tip,
      boolean headLed,
      double weight,
      double[] worldCone,
      double[] twistStiffness,
      double[] twistLimit
   ) {
      public double stiffnessAt(int j) {
         return at(this.stiffness, j);
      }

      public double bendAt(int j) {
         return at(this.bend, j);
      }

      public double coneAt(int j) {
         return Math.max(this.bendAt(j), at(this.cone, j));
      }

      public double radiusAt(int i) {
         return at(this.radius, i);
      }

      public double worldConeAt(int j) {
         return Math.max(this.coneAt(j), this.worldCone == null ? 0.0 : at(this.worldCone, j));
      }

      public double twistStiffnessAt(int j) {
         return this.twistStiffness == null ? 1.0 : at(this.twistStiffness, j);
      }

      public double twistLimitAt(int j) {
         return this.twistLimit == null ? 180.0 : at(this.twistLimit, j);
      }

      public AxialChain.Params scaled(double s) {
         if (s == 1.0) {
            return this;
         } else {
            double[] r = new double[this.radius.length];

            for (int i = 0; i < r.length; i++) {
               r[i] = this.radius[i] * s;
            }

            return new AxialChain.Params(
               this.damping,
               this.stiffness,
               this.bend,
               this.cone,
               r,
               this.asleepFactor,
               this.friction,
               this.flowStiffness,
               this.flowSpeed,
               this.tip > 0.0 ? this.tip * s : this.tip,
               this.headLed,
               this.weight,
               this.worldCone,
               this.twistStiffness,
               this.twistLimit
            );
         }
      }

      private static double at(double[] values, int i) {
         return values != null && values.length != 0 ? values[Math.max(0, Math.min(i, values.length - 1))] : 0.0;
      }
   }

   public record Water(double buoyancy, double dragAlong, double dragAcross, double[] follow) {
      public static final AxialChain.Water DEFAULT = new AxialChain.Water(1.05, 0.1, 0.45, new double[]{1.0});

      public double followAt(int j) {
         return this.follow != null && this.follow.length != 0 ? this.follow[Math.max(0, Math.min(j, this.follow.length - 1))] : 1.0;
      }
   }

   public interface World {
      AxialChain.World NONE = (c, r) -> Vec3.ZERO;

      Vec3 apply(Vec3 var1, double var2);

      default double depth(Vec3 worldCentre, double r, int particle) {
         Vec3 push = this.apply(worldCentre, r);
         return push.lengthSqr() > 0.0 ? push.length() : -r;
      }

      default void reach(Vec3 worldCentre, double radius, int particle) {
      }

      default boolean crosses(Vec3 a, Vec3 b, int particle) {
         return false;
      }

      default boolean clear(Vec3 worldCentre, double r, int particle) {
         return this.depth(worldCentre, r, particle) <= 0.0;
      }
   }
}

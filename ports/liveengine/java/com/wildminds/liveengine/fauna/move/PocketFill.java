package com.wildminds.liveengine.fauna.move;

import java.util.BitSet;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.body.nav.pathfinding.FaunaNeighborSource;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.MoveMode;

final class PocketFill {
   final AnimalHandle handle;
   final Pocket pocket;
   final double range;
   final Vec3 at;
   private final NavSolver.NeighborSource source;
   private final Map<MoveMode, Float> costs;
   private final PriorityQueue<NavNode> open;
   private static final Set<NavNode> SEEN = new HashSet<>();
   private final Set<NavNode> seen = SEEN;
   private int expanded;
   @Nullable
   private PocketFill.Cells cells;
   private int minX;
   private int maxX;
   private int minY;
   private int maxY;
   private int minZ;
   private int maxZ;

   private PocketFill(AnimalHandle handle, Pocket pocket, double range, NavSolver.NeighborSource source, NavNode start) {
      this.handle = handle;
      this.pocket = pocket;
      this.range = range;
      this.at = handle.bodyPosition();
      this.source = source;
      this.costs = handle.effectiveModeCost();
      this.open = new PriorityQueue<>(Comparator.comparingDouble(node -> -NavSolver.dist(node, start)));
      this.seen.clear();
      this.seen.add(start);
      this.open.add(start);
      this.minX = this.maxX = start.x();
      this.minY = this.maxY = start.y();
      this.minZ = this.maxZ = start.z();
   }

   @Nullable
   static PocketFill begin(AnimalHandle handle, Pocket pocket) {
      double range = pocket.reach();
      if (!(range <= 0.0) && !handle.onDeck() && !handle.gripped() && !Halter.of(handle).carrying()) {
         NavSolver.NeighborSource source = handle.pocketSource((int)Math.ceil(range) + 24);
         if (source == null) {
            return null;
         } else {
            NavNode start = source.start();
            if (start == null) {
               release(source);
               return null;
            } else {
               return new PocketFill(handle, pocket, range, source, start);
            }
         }
      } else {
         return null;
      }
   }

   PocketFill.Verdict step(int budget) {
      int taken = 0;

      while (!this.open.isEmpty()) {
         if (taken++ >= budget) {
            return PocketFill.Verdict.MORE;
         }

         NavNode node = this.open.poll();
         this.expanded++;

         for (NavSolver.Neighbor nb : this.source.sameModeNeighbors(node)) {
            if (this.offer(nb.to())) {
               return PocketFill.Verdict.FREE;
            }
         }

         for (ModeTransition transition : NavSolver.transitionsFrom(node.mode())) {
            if (this.active(transition.destination())) {
               for (NavNode target : this.source.transitionTargets(node, transition)) {
                  if (this.offer(target)) {
                     return PocketFill.Verdict.FREE;
                  }
               }
            }
         }

         if (this.source.reachedHorizon()) {
            return PocketFill.Verdict.FREE;
         }
      }

      this.cells = this.pack();
      return PocketFill.Verdict.TRAPPED;
   }

   int expanded() {
      return this.expanded;
   }

   @Nullable
   PocketFill.Cells cells() {
      return this.cells;
   }

   void release() {
      this.seen.clear();
      this.open.clear();
      release(this.source);
   }

   private boolean offer(NavNode to) {
      if (this.active(to.mode()) && this.seen.add(to)) {
         this.minX = Math.min(this.minX, to.x());
         this.maxX = Math.max(this.maxX, to.x());
         this.minY = Math.min(this.minY, to.y());
         this.maxY = Math.max(this.maxY, to.y());
         this.minZ = Math.min(this.minZ, to.z());
         this.maxZ = Math.max(this.maxZ, to.z());
         if (Math.max(this.maxX - this.minX, Math.max(this.maxY - this.minY, this.maxZ - this.minZ)) > 2.0 * this.range) {
            return true;
         } else {
            this.open.add(to);
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean active(MoveMode mode) {
      Float cost = this.costs.get(mode);
      return cost != null && Float.isFinite(cost);
   }

   private PocketFill.Cells pack() {
      int minX = Integer.MAX_VALUE;
      int minY = Integer.MAX_VALUE;
      int minZ = Integer.MAX_VALUE;
      int maxX = Integer.MIN_VALUE;
      int maxY = Integer.MIN_VALUE;
      int maxZ = Integer.MIN_VALUE;

      for (NavNode node : this.seen) {
         minX = Math.min(minX, node.x());
         minY = Math.min(minY, node.y());
         minZ = Math.min(minZ, node.z());
         maxX = Math.max(maxX, node.x());
         maxY = Math.max(maxY, node.y());
         maxZ = Math.max(maxZ, node.z());
      }

      int sx = maxX - minX + 1;
      int sy = maxY - minY + 1;
      int sz = maxZ - minZ + 1;
      BitSet bits = new BitSet(sx * sy * sz);

      for (NavNode node : this.seen) {
         bits.set(((node.y() - minY) * sz + (node.z() - minZ)) * sx + (node.x() - minX));
      }

      return new PocketFill.Cells(new BlockPos(minX, minY, minZ), sx, sy, sz, bits, bits.cardinality());
   }

   private static void release(NavSolver.NeighborSource source) {
      if (source instanceof FaunaNeighborSource fauna) {
         fauna.done();
      }
   }

   record Cells(BlockPos min, int sizeX, int sizeY, int sizeZ, BitSet bits, int count) {
   }

   static enum Verdict {
      MORE,
      FREE,
      TRAPPED;
   }
}

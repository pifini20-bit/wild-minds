package com.wildminds.liveengine.fauna.move;

import java.util.BitSet;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;

public final class Pocket {
   static final double MOVED = 4.0;
   private final AnimalHandle handle;
   private Pocket.State state = Pocket.State.NONE;
   @Nullable
   private BlockPos min;
   private int sizeX;
   private int sizeY;
   private int sizeZ;
   @Nullable
   private BitSet cells;
   private int count;
   private double range;
   @Nullable
   private Vec3 measuredAt;
   private boolean stale = true;
   private int fills;
   boolean queued;
   boolean again;
   @Nullable
   private UUID opener;
   private Consumer<UUID> freed = id -> {};

   public Pocket(AnimalHandle handle) {
      this.handle = handle;
   }

   public void onFreed(Consumer<UUID> listener) {
      this.freed = listener;
   }

   public Pocket.State state() {
      return this.state;
   }

   public boolean trapped() {
      return this.state == Pocket.State.TRAPPED;
   }

   public int cells() {
      return this.count;
   }

   public double range() {
      return this.range;
   }

   public int fills() {
      return this.fills;
   }

   public boolean measuring() {
      return this.queued;
   }

   public double reach() {
      SpeciesProfile.Social social = this.handle.species().social();
      return social.territoryRadius() * social.confinementScale();
   }

   public void suspect() {
      if (this.state == Pocket.State.NONE || this.stale) {
         if (this.queued) {
            this.again = true;
         } else {
            PocketQueue.enqueue(this.handle, this);
         }
      }
   }

   public void remeasure() {
      this.stale = true;
      this.suspect();
   }

   public void searched(double reach) {
      if (reach < this.reach()) {
         this.suspect();
      }
   }

   public void blockChanged(BlockPos pos, @Nullable UUID by) {
      if (this.state == Pocket.State.TRAPPED) {
         if (!this.touches(pos)) {
            return;
         }

         if (by != null) {
            this.opener = by;
         }

         this.stale = true;
         this.suspect();
      } else if (this.state == Pocket.State.FREE && this.measuredAt != null && this.measuredAt.distanceToSqr(Vec3.atCenterOf(pos)) <= this.range * this.range) {
         this.stale = true;
      }
   }

   public void stand(Vec3 at) {
      if (this.state == Pocket.State.TRAPPED) {
         if (this.contains(BlockPos.containing(at))) {
            return;
         }

         this.stale = true;
         this.suspect();
      } else if (this.state == Pocket.State.FREE && this.measuredAt != null && this.measuredAt.distanceTo(at) > 4.0) {
         this.stale = true;
      }
   }

   public boolean contains(BlockPos pos) {
      if (this.cells != null && this.min != null) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
               for (int dz = -1; dz <= 1; dz++) {
                  int i = this.index(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                  if (i >= 0 && this.cells.get(i)) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @Nullable
   public Vec3 centre() {
      return this.min == null ? null : new Vec3(this.min.getX() + this.sizeX * 0.5, this.min.getY(), this.min.getZ() + this.sizeZ * 0.5);
   }

   @Nullable
   public BlockPos farthest(Vec3 feared, Vec3 at) {
      if (this.cells != null && this.min != null) {
         BlockPos best = null;
         double bestScore = -1.0;

         for (int i = this.cells.nextSetBit(0); i >= 0; i = this.cells.nextSetBit(i + 1)) {
            int ix = i % this.sizeX;
            int iz = i / this.sizeX % this.sizeZ;
            int iy = i / (this.sizeX * this.sizeZ);
            Vec3 cell = new Vec3(this.min.getX() + ix + 0.5, this.min.getY() + iy, this.min.getZ() + iz + 0.5);
            double score = cell.distanceTo(feared) + cell.distanceTo(at);
            if (score > bestScore) {
               bestScore = score;
               best = new BlockPos(this.min.getX() + ix, this.min.getY() + iy, this.min.getZ() + iz);
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private boolean touches(BlockPos pos) {
      if (this.min == null) {
         return false;
      } else {
         int side = (int)Math.ceil(this.handle.bounds().getXsize() * 0.5) + 1;
         int up = (int)Math.ceil(this.handle.bounds().getYsize()) + 1;
         return pos.getX() >= this.min.getX() - side
            && pos.getX() < this.min.getX() + this.sizeX + side
            && pos.getY() >= this.min.getY() - 1
            && pos.getY() < this.min.getY() + this.sizeY + up
            && pos.getZ() >= this.min.getZ() - side
            && pos.getZ() < this.min.getZ() + this.sizeZ + side;
      }
   }

   private int index(int x, int y, int z) {
      int ix = x - this.min.getX();
      int iy = y - this.min.getY();
      int iz = z - this.min.getZ();
      return ix >= 0 && iy >= 0 && iz >= 0 && ix < this.sizeX && iy < this.sizeY && iz < this.sizeZ ? (iy * this.sizeZ + iz) * this.sizeX + ix : -1;
   }

   void measured(Pocket.State verdict, double range, Vec3 at, @Nullable PocketFill.Cells pocket) {
      UUID let = this.state == Pocket.State.TRAPPED && verdict == Pocket.State.FREE ? this.opener : null;
      if (verdict != Pocket.State.TRAPPED) {
         this.opener = null;
      }

      this.fills++;
      this.range = range;
      this.measuredAt = at;
      this.stale = false;
      this.state = verdict;
      if (verdict == Pocket.State.TRAPPED && pocket != null) {
         this.min = pocket.min();
         this.sizeX = pocket.sizeX();
         this.sizeY = pocket.sizeY();
         this.sizeZ = pocket.sizeZ();
         this.cells = pocket.bits();
         this.count = pocket.count();
      } else {
         this.min = null;
         this.cells = null;
         this.count = 0;
      }

      if (let != null) {
         this.freed.accept(let);
      }
   }

   public static enum State {
      NONE,
      FREE,
      TRAPPED;
   }
}

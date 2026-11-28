package com.wildminds.liveengine.anim.core.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import com.wildminds.liveengine.anim.core.math.Box;
import com.wildminds.liveengine.anim.core.math.GameMath;

public final class GatherCache {
   public static final double PAD = 0.25;
   private final Box[] region;
   private final List<Box>[] boxes;
   private final List<Box>[] view;
   private final int[] tick;
   private final GatherCache.Index[] index;
   private int[] found = new int[64];
   private final int[] served;
   private final long[] mark;
   private final boolean[] fleeting;
   private final boolean[] contextual;
   private final VoxelView[] voxel;
   private final boolean[] voxelTried;
   private int gathers;
   private int hits;
   private static final int INDEX_AFTER = 3;
   public static final double SLACK = 0.5;

   public GatherCache(int particles) {
      this.region = new Box[particles];
      this.boxes = new List[particles];
      this.view = new List[particles];
      this.index = new GatherCache.Index[particles];

      for (int i = 0; i < particles; i++) {
         this.view[i] = new ArrayList<>();
         this.index[i] = new GatherCache.Index();
      }

      this.tick = new int[particles];
      this.served = new int[particles];
      this.mark = new long[particles];
      this.fleeting = new boolean[particles];
      this.contextual = new boolean[particles];
      this.voxel = new VoxelView[particles];
      this.voxelTried = new boolean[particles];
      Arrays.fill(this.tick, Integer.MIN_VALUE);
   }

   public List<Box> boxes(int i, int now, Box query, Function<Box, List<Box>> gather) {
      Box seen = query.inflate(0.5);
      Box have = this.region[i];
      if (this.tick[i] == now && have != null && !this.fleeting[i] && contains(have, seen)) {
         this.hits++;
      } else {
         this.hold(i, seen, gather.apply(seen), 0L, false);
         this.tick[i] = now;
      }

      return this.slice(i, seen);
   }

   public List<Box> boxes(int i, Box query, GatherCache.Source source) {
      Box seen = query.inflate(0.5);
      this.reach(i, seen, source);
      return this.slice(i, seen);
   }

   public void reach(int i, Box seen, GatherCache.Source source) {
      Box have = this.region[i];
      if (have != null && !this.fleeting[i] && contains(have, seen) && !source.changedSince(have, this.mark[i])) {
         this.mark[i] = source.mark();
         this.hits++;
      } else {
         Box read = new Box(
            Math.floor(seen.minX - 0.5),
            Math.floor(seen.minY - 0.5),
            Math.floor(seen.minZ - 0.5),
            Math.ceil(seen.maxX + 0.5),
            Math.ceil(seen.maxY + 0.5),
            Math.ceil(seen.maxZ + 0.5)
         );
         long at = source.mark();
         List<Box> list = source.gather(read);
         this.hold(i, read, list, at, source.lastGatherVolatile());
         this.contextual[i] = source.lastGatherContextual();
      }
   }

   public VoxelView voxels(int i, Box query, GatherCache.Source source) {
      Box seen = query.inflate(0.5);
      this.reach(i, seen, source);
      if (!this.voxelTried[i]) {
         this.voxelTried[i] = true;
         this.voxel[i] = VoxelView.of(this.boxes[i]);
      }

      VoxelView v = this.voxel[i];
      return v == null ? null : v.over(seen);
   }

   public void invalidate() {
      Arrays.fill(this.region, null);
   }

   public void invalidateContextual() {
      for (int i = 0; i < this.region.length; i++) {
         if (this.contextual[i]) {
            this.region[i] = null;
         }
      }
   }

   private void hold(int i, Box read, List<Box> list, long at, boolean moving) {
      this.region[i] = read;
      this.boxes[i] = list;
      this.served[i] = 0;
      this.voxelTried[i] = false;
      this.voxel[i] = null;
      this.contextual[i] = false;
      this.mark[i] = at;
      this.fleeting[i] = moving;
      this.gathers++;
   }

   private List<Box> slice(int i, Box seen) {
      List<Box> slice = this.view[i];
      slice.clear();
      List<Box> held = this.boxes[i];
      if (this.served[i]++ < 3) {
         for (Box box : held) {
            if (box.intersects(seen)) {
               slice.add(box);
            }
         }

         return slice;
      } else {
         GatherCache.Index grid = this.index[i];
         if (this.served[i] == 4) {
            grid.build(held);
         }

         if (grid.w == 0) {
            return slice;
         } else {
            int ax = Math.max(0, GameMath.floor(seen.minX - grid.extentX - 1.0E-6) - grid.x0);
            int bx = Math.min(grid.w - 1, GameMath.floor(seen.maxX) - grid.x0);
            int ay = Math.max(0, GameMath.floor(seen.minY - grid.extentY - 1.0E-6) - grid.y0);
            int by = Math.min(grid.h - 1, GameMath.floor(seen.maxY) - grid.y0);
            int az = Math.max(0, GameMath.floor(seen.minZ - grid.extentZ - 1.0E-6) - grid.z0);
            int bz = Math.min(grid.d - 1, GameMath.floor(seen.maxZ) - grid.z0);
            int count = 0;

            for (int z = az; z <= bz; z++) {
               for (int y = ay; y <= by; y++) {
                  int row = (z * grid.h + y) * grid.w;

                  for (int x = ax; x <= bx; x++) {
                     for (int k = grid.head[row + x]; k >= 0; k = grid.next[k]) {
                        if (held.get(k).intersects(seen)) {
                           if (count == this.found.length) {
                              this.found = Arrays.copyOf(this.found, count * 2);
                           }

                           this.found[count++] = k;
                        }
                     }
                  }
               }
            }

            for (int a = 1; a < count; a++) {
               int kx = this.found[a];

               int b;
               for (b = a - 1; b >= 0 && this.found[b] > kx; b--) {
                  this.found[b + 1] = this.found[b];
               }

               this.found[b + 1] = kx;
            }

            for (int c = 0; c < count; c++) {
               slice.add(held.get(this.found[c]));
            }

            return slice;
         }
      }
   }

   public static Box view(Box query) {
      return query.inflate(0.25);
   }

   private static boolean contains(Box outer, Box inner) {
      return inner.minX >= outer.minX
         && inner.maxX <= outer.maxX
         && inner.minY >= outer.minY
         && inner.maxY <= outer.maxY
         && inner.minZ >= outer.minZ
         && inner.maxZ <= outer.maxZ;
   }

   public int gathers() {
      return this.gathers;
   }

   public int hits() {
      return this.hits;
   }

   private static final class Index {
      int x0;
      int y0;
      int z0;
      int w;
      int h;
      int d;
      double extentX;
      double extentY;
      double extentZ;
      int[] head = new int[0];
      int[] next = new int[0];

      void build(List<Box> boxes) {
         int n = boxes.size();
         if (n == 0) {
            this.w = this.h = this.d = 0;
         } else {
            int minX = Integer.MAX_VALUE;
            int minY = Integer.MAX_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int maxY = Integer.MIN_VALUE;
            int maxZ = Integer.MIN_VALUE;
            this.extentX = this.extentY = this.extentZ = 0.0;

            for (Box box : boxes) {
               int cx = GameMath.floor(box.minX);
               int cy = GameMath.floor(box.minY);
               int cz = GameMath.floor(box.minZ);
               minX = Math.min(minX, cx);
               minY = Math.min(minY, cy);
               minZ = Math.min(minZ, cz);
               maxX = Math.max(maxX, cx);
               maxY = Math.max(maxY, cy);
               maxZ = Math.max(maxZ, cz);
               this.extentX = Math.max(this.extentX, box.maxX - box.minX);
               this.extentY = Math.max(this.extentY, box.maxY - box.minY);
               this.extentZ = Math.max(this.extentZ, box.maxZ - box.minZ);
            }

            this.x0 = minX;
            this.y0 = minY;
            this.z0 = minZ;
            this.w = maxX - minX + 1;
            this.h = maxY - minY + 1;
            this.d = maxZ - minZ + 1;
            int cells = this.w * this.h * this.d;
            if (this.head.length < cells) {
               this.head = new int[cells];
            }

            Arrays.fill(this.head, 0, cells, -1);
            if (this.next.length < n) {
               this.next = new int[n];
            }

            int k = n - 1;

            while (k >= 0) {
               Box box = boxes.get(k);
               int cell = ((GameMath.floor(box.minZ) - this.z0) * this.h + (GameMath.floor(box.minY) - this.y0)) * this.w
                  + (GameMath.floor(box.minX) - this.x0);
               this.next[k] = this.head[cell];
               this.head[cell] = k--;
            }
         }
      }
   }

   public interface Source {
      List<Box> gather(Box var1);

      long mark();

      boolean changedSince(Box var1, long var2);

      default boolean lastGatherVolatile() {
         return false;
      }

      default boolean lastGatherContextual() {
         return false;
      }
   }
}

package com.wildminds.liveengine.anim.core.limb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class GaitPlan {
   private static final double PAIR_WITHIN_PX = 16.0;
   public final int[] pair;
   public final int[][] adjacent;
   public final int[] order;
   public final int[] diagonal;
   public final int[] rank;

   private GaitPlan(int[] pair, int[][] adjacent, int[] order, int[] diagonal, int[] rank) {
      this.pair = pair;
      this.adjacent = adjacent;
      this.order = order;
      this.diagonal = diagonal;
      this.rank = rank;
   }

   public boolean isFront(int i) {
      return i >= 0 && i < this.rank.length && this.rank[i] == 0;
   }

   public static GaitPlan of(double[] x, double[] y, double[] z) {
      int n = x.length;
      int[] pair = new int[n];

      for (int a = 0; a < n; a++) {
         pair[a] = -1;
         if (!Double.isNaN(x[a])) {
            double best = 16.0;

            for (int b = 0; b < n; b++) {
               if (b != a && !Double.isNaN(x[b])) {
                  double d = Math.hypot(Math.hypot(-x[a] - x[b], y[a] - y[b]), z[a] - z[b]);
                  if (d < best) {
                     best = d;
                     pair[a] = b;
                  }
               }
            }
         }
      }

      int[] side = new int[n];
      int[] rank = new int[n];

      for (int ax = 0; ax < n; ax++) {
         if (!Double.isNaN(x[ax])) {
            side[ax] = x[ax] >= 0.0 ? 0 : 1;

            for (int bx = 0; bx < n; bx++) {
               if (bx != ax && !Double.isNaN(x[bx]) && (x[bx] >= 0.0 ? 0 : 1) == side[ax] && (z[bx] < z[ax] || z[bx] == z[ax] && bx < ax)) {
                  rank[ax]++;
               }
            }
         }
      }

      int[][] adjacent = new int[n][];
      int[] diagonal = new int[n];

      for (int axx = 0; axx < n; axx++) {
         List<Integer> near = new ArrayList<>();
         if (pair[axx] >= 0) {
            near.add(pair[axx]);
         }

         if (!Double.isNaN(x[axx])) {
            for (int bxx = 0; bxx < n; bxx++) {
               if (bxx != axx && bxx != pair[axx] && !Double.isNaN(x[bxx]) && side[bxx] == side[axx] && Math.abs(rank[bxx] - rank[axx]) == 1) {
                  near.add(bxx);
               }
            }
         }

         adjacent[axx] = near.stream().mapToInt(Integer::intValue).toArray();
         diagonal[axx] = rank[axx] + side[axx] & 1;
      }

      Integer[] boxed = new Integer[n];

      for (int i = 0; i < n; i++) {
         boxed[i] = i;
      }

      Arrays.sort(
         boxed,
         (axx, bxxx) -> diagonal[axx] != diagonal[bxxx]
            ? Integer.compare(diagonal[axx], diagonal[bxxx])
            : (rank[axx] != rank[bxxx] ? Integer.compare(rank[axx], rank[bxxx]) : Integer.compare(axx, bxxx))
      );
      int[] order = new int[n];

      for (int i = 0; i < n; i++) {
         order[i] = boxed[i];
      }

      return new GaitPlan(pair, adjacent, order, diagonal, rank);
   }

   public boolean down(int i, FootStep[] feet) {
      for (int b : this.adjacent[i]) {
         if (!feet[b].grounded()) {
            return false;
         }
      }

      return true;
   }

   public boolean pairDown(int i, FootStep[] feet) {
      return this.pair[i] < 0 || feet[this.pair[i]].grounded();
   }

   public boolean pairLetGo(int i, FootStep[] feet) {
      return this.pair[i] >= 0 && feet[this.pair[i]].pin == null && feet[this.pair[i]].mode == FootStep.Mode.PINNED;
   }

   public boolean pairRested(int i, FootStep[] feet) {
      return this.pair[i] < 0 || feet[this.pair[i]].sinceLanded >= 1;
   }

   public boolean pairHalfway(int i, FootStep[] feet) {
      int p = this.pair[i];
      return p >= 0 && feet[p].grounded() ? feet[p].sinceLanded >= feet[i].trotWait() : true;
   }

   public boolean rested(int i, FootStep[] feet) {
      for (int b : this.adjacent[i]) {
         if (feet[b].sinceLanded < 1) {
            return false;
         }
      }

      return true;
   }
}

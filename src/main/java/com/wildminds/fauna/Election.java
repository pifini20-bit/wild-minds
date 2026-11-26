package com.wildminds.fauna;

import java.util.Collection;
import java.util.function.ToDoubleFunction;
import org.jspecify.annotations.Nullable;

/**
 * Choosing whom a drive is about (Dragons Library's fauna.drive.Election): the best scoring, but the one it already has
 * keeps the choice unless another scores twice as high, so it does not flicker between two.
 */
public final class Election {
   private Election() {
   }

   public static <T> @Nullable T elect(@Nullable T current, Collection<T> candidates, ToDoubleFunction<T> score) {
      T best = null;
      double bestScore = 0.0;
      for (T c : candidates) {
         double v = score.applyAsDouble(c);
         if (v > 0.0 && v > bestScore) {
            bestScore = v;
            best = c;
         }
      }

      if (best == null || current == null || best == current || !candidates.contains(current)) {
         return best;
      }

      double incumbent = score.applyAsDouble(current);
      return incumbent > 0.0 && bestScore < incumbent * 2.0 ? current : best;
   }
}

package com.wildminds.liveengine.genetics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;

public final class PaletteTaxonomyRegistry {
   private static final Map<Identifier, PaletteCoord> REGISTRY = new HashMap<>();

   private PaletteTaxonomyRegistry() {
   }

   public static void register(Identifier paletteId, PaletteCoord coord) {
      REGISTRY.put(paletteId, coord);
   }

   public static PaletteCoord get(Identifier paletteId) {
      return REGISTRY.get(paletteId);
   }

   public static List<Identifier> nearestByFineDistance(List<Identifier> bucket, Identifier anchorId) {
      PaletteCoord anchor = REGISTRY.get(anchorId);
      if (anchor != null && bucket.size() >= 2) {
         int best = Integer.MAX_VALUE;
         List<Identifier> nearest = new ArrayList<>();

         for (Identifier candidate : bucket) {
            PaletteCoord coord = REGISTRY.get(candidate);
            if (coord == null) {
               return bucket;
            }

            int distance = anchor.fineDistance(coord);
            if (distance < best) {
               best = distance;
               nearest.clear();
            }

            if (distance == best) {
               nearest.add(candidate);
            }
         }

         return nearest;
      } else {
         return bucket;
      }
   }

   public static TreeMap<Integer, List<Identifier>> findCandidatesByTier(List<Identifier> candidates, Identifier anchorId, int maxTier) {
      PaletteCoord anchor = REGISTRY.get(anchorId);
      TreeMap<Integer, List<Identifier>> buckets = new TreeMap<>();

      for (Identifier candidate : candidates) {
         PaletteCoord coord = REGISTRY.get(candidate);
         int tier;
         if (anchor != null && coord != null) {
            tier = anchor.tierDistance(coord);
         } else {
            tier = Integer.MAX_VALUE;
         }

         if (maxTier < 0 || tier <= maxTier || tier == Integer.MAX_VALUE) {
            buckets.computeIfAbsent(tier, k -> new ArrayList<>()).add(candidate);
         }
      }

      return buckets;
   }

   public static void clear() {
      REGISTRY.clear();
   }

   public static int size() {
      return REGISTRY.size();
   }
}

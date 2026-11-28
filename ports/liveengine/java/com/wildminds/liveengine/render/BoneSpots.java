package com.wildminds.liveengine.render;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class BoneSpots {
   public static final int STALE_TICKS = 5;
   private static final Map<Integer, Map<String, BoneSpots.Spot>> SPOTS = new HashMap<>();

   private BoneSpots() {
   }

   public static void store(int entityId, String bone, Vec3 offset, long tick) {
      SPOTS.computeIfAbsent(entityId, id -> new HashMap<>()).put(bone, new BoneSpots.Spot(offset, tick));
   }

   public static Vec3 get(Entity body, String bone, long tick) {
      Map<String, BoneSpots.Spot> spots = SPOTS.get(body.getId());
      if (spots == null) {
         return null;
      } else {
         BoneSpots.Spot spot = spots.get(bone);
         return spot != null && tick - spot.tick() <= 5L ? body.position().add(spot.at()) : null;
      }
   }

   public static void forget(int entityId) {
      SPOTS.remove(entityId);
   }

   private record Spot(Vec3 at, long tick) {
   }
}

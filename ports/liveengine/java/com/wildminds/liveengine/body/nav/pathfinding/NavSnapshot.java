package com.wildminds.liveengine.body.nav.pathfinding;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayProfile;
import com.wildminds.liveengine.body.locomotion.DiveModule;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.fauna.api.MoveMode;
import com.wildminds.liveengine.fauna.move.MoveTuning;
import com.wildminds.liveengine.interop.Decks;
import com.wildminds.liveengine.interop.SubLevels;

public final class NavSnapshot {
   private NavSnapshot() {
   }

   public static FaunaNeighborSource of(FaunaBase body, BlockPos goal) {
      Vec3 bodyAt = body.position();
      Object deck = Decks.of(body);
      if (deck != null && SubLevels.inPlot(body.level(), Vec3.atBottomCenterOf(goal))) {
         Vec3 place = Decks.place(deck, bodyAt);
         if (place != null) {
            bodyAt = place;
         }
      }

      int radius = (int)Math.ceil(body.navRange()) + 24;
      return around(body, bodyAt, radius);
   }

   public static FaunaNeighborSource around(FaunaBase body, int radius) {
      return around(body, body.position(), radius);
   }

   private static FaunaNeighborSource around(FaunaBase body, Vec3 bodyAt, int radius) {
      BlockPos from = BlockPos.containing(bodyAt);
      BlockPos min = from.offset(-radius, -radius, -radius);
      BlockPos max = from.offset(radius, radius, radius);
      PathNavigationRegion region = new PathNavigationRegion(body.level(), min, max);
      Map<MoveMode, Float> costs = body.effectiveModeCost();
      return new FaunaNeighborSource(
         body,
         region,
         min,
         max,
         body.currentMode(),
         Float.isFinite(costs.get(MoveMode.AIR)),
         Float.isFinite(costs.get(MoveMode.WATER)),
         body.componentRegistry.get(DiveModule.class) != null,
         body.profile().opensDoors,
         body.hopHeight(),
         withImmunity(withWater(body.species().movement().hazards(), costs), body.immunity()),
         bodyAt
      );
   }

   static Map<PathType, Float> withImmunity(Map<PathType, Float> hazards, SpeciesGameplayProfile.Immunity immune) {
      Map<PathType, Float> out = new EnumMap<>(PathType.class);
      cost(out, PathType.FIRE, immune.fire());
      cost(out, PathType.FIRE_IN_NEIGHBOR, immune.fire());
      cost(out, PathType.LAVA, immune.lava());
      cost(out, PathType.DAMAGING, immune.spikes());
      cost(out, PathType.DAMAGING_IN_NEIGHBOR, immune.spikes());
      out.putAll(hazards);
      return out;
   }

   private static void cost(Map<PathType, Float> out, PathType type, boolean immune) {
      out.put(type, immune ? 0.0F : type.getMalus());
   }

   static Map<PathType, Float> withWater(Map<PathType, Float> hazards, Map<MoveMode, Float> costs) {
      if (hazards.containsKey(PathType.WATER)) {
         return hazards;
      } else {
         float water = costs.getOrDefault(MoveMode.WATER, Float.POSITIVE_INFINITY);
         float ground = costs.getOrDefault(MoveMode.GROUND, Float.POSITIVE_INFINITY);
         if (Float.isFinite(water) && Float.isFinite(ground) && !(ground <= 0.0F)) {
            Map<PathType, Float> out = new EnumMap<>(PathType.class);
            out.putAll(hazards);
            out.put(PathType.WATER, MoveTuning.hazardMalus(Math.max(0.0F, water / ground - 1.0F)));
            return out;
         } else {
            return hazards;
         }
      }
   }
}

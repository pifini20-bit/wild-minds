package com.wildminds.liveengine.body.nav.pathfinding;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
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

   static Map<BlockPathTypes, Float> withImmunity(Map<BlockPathTypes, Float> hazards, SpeciesGameplayProfile.Immunity immune) {
      Map<BlockPathTypes, Float> out = new EnumMap<>(BlockPathTypes.class);
      cost(out, BlockPathTypes.DAMAGE_FIRE, immune.fire());
      cost(out, BlockPathTypes.DANGER_FIRE, immune.fire());
      cost(out, BlockPathTypes.LAVA, immune.lava());
      cost(out, BlockPathTypes.DAMAGE_OTHER, immune.spikes());
      cost(out, BlockPathTypes.DANGER_OTHER, immune.spikes());
      out.putAll(hazards);
      return out;
   }

   private static void cost(Map<BlockPathTypes, Float> out, BlockPathTypes type, boolean immune) {
      out.put(type, immune ? 0.0F : type.getMalus());
   }

   static Map<BlockPathTypes, Float> withWater(Map<BlockPathTypes, Float> hazards, Map<MoveMode, Float> costs) {
      if (hazards.containsKey(BlockPathTypes.WATER)) {
         return hazards;
      } else {
         float water = costs.getOrDefault(MoveMode.WATER, Float.POSITIVE_INFINITY);
         float ground = costs.getOrDefault(MoveMode.GROUND, Float.POSITIVE_INFINITY);
         if (Float.isFinite(water) && Float.isFinite(ground) && !(ground <= 0.0F)) {
            Map<BlockPathTypes, Float> out = new EnumMap<>(BlockPathTypes.class);
            out.putAll(hazards);
            out.put(BlockPathTypes.WATER, MoveTuning.hazardMalus(Math.max(0.0F, water / ground - 1.0F)));
            return out;
         } else {
            return hazards;
         }
      }
   }
}

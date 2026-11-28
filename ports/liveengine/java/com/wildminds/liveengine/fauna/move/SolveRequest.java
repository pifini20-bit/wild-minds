package com.wildminds.liveengine.fauna.move;

import java.util.Map;
import net.minecraft.core.BlockPos;
import com.wildminds.liveengine.fauna.api.MoveMode;

public record SolveRequest(
   NavSolver.NeighborSource source, BlockPos goal, MoveMode goalMode, Map<MoveMode, Float> modeCost, float range, long generation, NavSolver.DangerField danger
) {
   public SolveRequest(NavSolver.NeighborSource source, BlockPos goal, MoveMode goalMode, Map<MoveMode, Float> modeCost, float range, long generation) {
      this(source, goal, goalMode, modeCost, range, generation, NavSolver.DangerField.NONE);
   }
}

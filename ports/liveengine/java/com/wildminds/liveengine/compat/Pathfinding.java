package com.wildminds.liveengine.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import com.wildminds.liveengine.compat.v20.PathfindingImpl;

public final class Pathfinding {
   private Pathfinding() {
   }

   public static boolean pathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
      return PathfindingImpl.pathfindable(state, level, pos, type);
   }
}

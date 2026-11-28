package com.wildminds.liveengine.platform.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import com.wildminds.liveengine.platform.world.ChunkTickets;

/** Forced chunks (Forge's per-owner tickets become the level's plain forced chunks). */
final class FabricChunkTickets implements ChunkTickets {
   @Override
   public boolean force(ServerLevel level, BlockPos owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
      return level.setChunkForced(chunkX, chunkZ, add);
   }
}

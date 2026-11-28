package com.wildminds.liveengine.platform.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import com.wildminds.port.forge.common.world.ForgeChunkManager;
import com.wildminds.liveengine.platform.world.ChunkTickets;

final class ForgeChunkTickets implements ChunkTickets {
   private final String modId;

   ForgeChunkTickets(Identifier id) {
      this.modId = id.getNamespace();
   }

   @Override
   public boolean force(ServerLevel level, BlockPos owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
      return ForgeChunkManager.forceChunk(level, this.modId, owner, chunkX, chunkZ, add, ticking);
   }
}

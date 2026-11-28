package com.wildminds.liveengine.platform.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.world.ForgeChunkManager;
import com.wildminds.liveengine.platform.world.ChunkTickets;

final class ForgeChunkTickets implements ChunkTickets {
   private final String modId;

   ForgeChunkTickets(ResourceLocation id) {
      this.modId = id.getNamespace();
   }

   @Override
   public boolean force(ServerLevel level, BlockPos owner, int chunkX, int chunkZ, boolean add, boolean ticking) {
      return ForgeChunkManager.forceChunk(level, this.modId, owner, chunkX, chunkZ, add, ticking);
   }
}

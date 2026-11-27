package com.wildminds.test;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Chunks kept loaded for tests that fly over the arenas, counted: tests running side by side share chunks, and one
 * test letting go of a chunk must not freeze another's creatures in it.
 */
final class TestChunks {
   private static final Map<Long, Integer> HELD = new HashMap<>();

   private TestChunks() {
   }

   static synchronized void hold(ServerLevel level, int x, int z) {
      long key = ChunkPos.pack(x, z);
      if (HELD.merge(key, 1, Integer::sum) == 1) {
         level.setChunkForced(x, z, true);
      }
   }

   static synchronized void release(ServerLevel level, int x, int z) {
      long key = ChunkPos.pack(x, z);
      Integer n = HELD.get(key);
      if (n == null) {
         return;
      }

      if (n <= 1) {
         HELD.remove(key);
         level.setChunkForced(x, z, false);
      } else {
         HELD.put(key, n - 1);
      }
   }
}

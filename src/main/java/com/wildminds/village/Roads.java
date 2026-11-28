package com.wildminds.village;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The road from a new house's door to its village's bell: a way found over the ground (steps of at most one block, round
 * buildings, along the village's streets where they go its way, across water where it must), then laid three wide in the
 * village's style: a dirt path, smooth sandstone in the desert, and a plank bridge over water. A road never leaves the
 * ground it is given ({@code inside}: the village's own), neither in the way found nor in what is laid.
 */
public final class Roads {
   /** How far round the two ends the way may go looking. */
   private static final int MARGIN = 24;
   /** The most ground looked at for one road. */
   private static final int MAX_NODES = 40_000;

   private Roads() {
   }

   /**
    * The way from {@code from} to {@code to} over the ground, each step a surface block (the block one walks on), or an
    * empty list if there is none. Within {@code open} blocks of {@code openAround} the ground counts as level at its height
    * (a house just built there is no obstacle to its own road).
    */
   public static List<BlockPos> find(ServerLevel level, BlockPos from, BlockPos to, BlockPos openAround, int open, Predicate<BlockPos> inside) {
      int minX = Math.min(from.getX(), to.getX()) - MARGIN;
      int minZ = Math.min(from.getZ(), to.getZ()) - MARGIN;
      int maxX = Math.max(from.getX(), to.getX()) + MARGIN;
      int maxZ = Math.max(from.getZ(), to.getZ()) + MARGIN;
      Map<Long, Integer> heights = new HashMap<>();
      Map<Long, Float> cost = new HashMap<>();
      Map<Long, Long> came = new HashMap<>();
      PriorityQueue<long[]> open_ = new PriorityQueue<>((a, b) -> Float.compare(Float.intBitsToFloat((int)a[1]), Float.intBitsToFloat((int)b[1])));
      long start = key(from.getX(), from.getZ());
      cost.put(start, 0.0F);
      open_.add(new long[]{start, Float.floatToIntBits(heuristic(from.getX(), from.getZ(), to))});
      int seen = 0;
      while (!open_.isEmpty() && seen++ < MAX_NODES) {
         long here = open_.poll()[0];
         int x = (int)(here >> 32);
         int z = (int)here;
         if (Math.max(Math.abs(x - to.getX()), Math.abs(z - to.getZ())) <= 2) {
            List<BlockPos> way = new ArrayList<>();
            for (Long k = here; k != null; k = came.get(k)) {
               int kx = (int)(k >> 32);
               int kz = (int)(long)k;
               way.add(new BlockPos(kx, height(level, heights, kx, kz, openAround, open), kz));
            }
            Collections.reverse(way);
            return way;
         }

         int h = height(level, heights, x, z, openAround, open);
         float base = cost.get(here);
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (dx == 0 && dz == 0) {
                  continue;
               }

               int nx = x + dx;
               int nz = z + dz;
               if (nx < minX || nx > maxX || nz < minZ || nz > maxZ) {
                  continue;
               }

               float step = step(level, heights, h, nx, nz, from, to, openAround, open);
               if (step < 0 || !inside.test(new BlockPos(nx, height(level, heights, nx, nz, openAround, open), nz))) {
                  continue;
               }

               if (dx != 0 && dz != 0) {
                  // (no cutting a corner past a wall)
                  if (step(level, heights, h, x + dx, z, from, to, openAround, open) < 0 || step(level, heights, h, x, z + dz, from, to, openAround, open) < 0) {
                     continue;
                  }

                  step *= 1.41F;
               }

               long next = key(nx, nz);
               float c = base + step;
               Float known = cost.get(next);
               if (known == null || c < known) {
                  cost.put(next, c);
                  came.put(next, here);
                  open_.add(new long[]{next, Float.floatToIntBits(c + heuristic(nx, nz, to))});
               }
            }
         }
      }

      return List.of();
   }

   /**
    * Lays the road along {@code way} in {@code style} (a village style: plains, desert, savanna, snowy, taiga...); how many
    * blocks it changed.
    */
   public static int lay(ServerLevel level, List<BlockPos> way, String style, Predicate<BlockPos> inside) {
      RandomSource random = level.getRandom();
      BlockState path = "desert".equals(style) ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState();
      BlockState bridge = (switch (style) {
         case "desert" -> Blocks.SMOOTH_SANDSTONE;
         case "savanna" -> Blocks.ACACIA_PLANKS;
         case "snowy", "taiga" -> Blocks.SPRUCE_PLANKS;
         default -> Blocks.OAK_PLANKS;
      }).defaultBlockState();
      Map<Long, Boolean> centre = new HashMap<>();
      for (BlockPos w : way) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               long k = key(w.getX() + dx, w.getZ() + dz);
               boolean middle = dx == 0 && dz == 0;
               centre.merge(k, middle, Boolean::logicalOr);
            }
         }
      }

      int laid = 0;
      for (Map.Entry<Long, Boolean> e : centre.entrySet()) {
         int x = (int)(e.getKey() >> 32);
         int z = (int)(long)e.getKey();
         // (the road's edges ragged, as a worn road is)
         if (!e.getValue() && random.nextFloat() < 0.3F) {
            continue;
         }

         BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
         if (!inside.test(top)) {
            continue;
         }

         BlockState ground = level.getBlockState(top);
         BlockState lay;
         if (ground.getFluidState().is(net.minecraft.tags.FluidTags.WATER) && ground.getFluidState().isSource()) {
            lay = bridge;
         } else if (paveable(ground, style)) {
            lay = path;
         } else {
            continue;
         }

         // (grass, flowers and snow on it cleared away)
         BlockPos above = top.above();
         BlockState over = level.getBlockState(above);
         if (!over.isAir()) {
            if (!over.canBeReplaced() || !over.getFluidState().isEmpty()) {
               continue;
            }

            level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
         }

         if (!ground.is(lay.getBlock())) {
            level.setBlock(top, lay, Block.UPDATE_ALL);
            laid++;
         }
      }

      return laid;
   }

   /** Ground a road may be laid on: the soil of the land (and in the desert, its sand). */
   private static boolean paveable(BlockState ground, String style) {
      if (ground.is(Blocks.DIRT_PATH)) {
         return !"desert".equals(style);
      }

      return ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT) || ground.is(Blocks.COARSE_DIRT) || ground.is(Blocks.PODZOL)
         || ground.is(Blocks.MYCELIUM) || ground.is(Blocks.ROOTED_DIRT) || ground.is(Blocks.SNOW_BLOCK)
         || "desert".equals(style) && (ground.is(BlockTags.SAND) || ground.is(Blocks.SANDSTONE));
   }

   /** The cost of stepping from height {@code h} onto ({@code x}, {@code z}), or -1 if one can't. */
   private static float step(ServerLevel level, Map<Long, Integer> heights, int h, int x, int z, BlockPos from, BlockPos to, BlockPos openAround, int open) {
      int nh = height(level, heights, x, z, openAround, open);
      int climb = Math.abs(nh - h);
      if (climb > 1) {
         return -1;
      }

      boolean end = Math.max(Math.abs(x - from.getX()), Math.abs(z - from.getZ())) <= 1 || Math.max(Math.abs(x - to.getX()), Math.abs(z - to.getZ())) <= 2
         || Math.max(Math.abs(x - openAround.getX()), Math.abs(z - openAround.getZ())) <= open;
      BlockState ground = level.getBlockState(new BlockPos(x, nh, z));
      float c;
      if (ground.is(Blocks.DIRT_PATH) || ground.is(Blocks.SMOOTH_SANDSTONE) || ground.is(BlockTags.PLANKS) && !end && level.getBlockState(new BlockPos(x, nh - 1, z)).getFluidState().isSource()) {
         // a street already there, or a bridge: the way to go
         c = 0.6F;
      } else if (!ground.getFluidState().isEmpty()) {
         if (!ground.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) {
            return -1;
         }

         c = 6.0F;
      } else if (natural(ground) || end) {
         c = 1.0F;
      } else {
         // somebody's house, wall or farm: round it
         return -1;
      }

      return c + climb;
   }

   /** Ground as it lies: soil and what grows on it (26.2: substrate_overworld holds grass, moss and mud), sand, stone, snow, gravel. */
   private static boolean natural(BlockState ground) {
      return ground.is(BlockTags.SUBSTRATE_OVERWORLD) || ground.is(BlockTags.SAND) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.GRAVEL)
         || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.SNOW) || ground.is(Blocks.CLAY) || ground.is(Blocks.SANDSTONE)
         || ground.is(Blocks.ICE) || ground.is(Blocks.PACKED_ICE) || ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.MOSS_BLOCK)
         || ground.is(Blocks.MUD);
   }

   /** The height of the block one walks on at ({@code x}, {@code z}). */
   private static int height(ServerLevel level, Map<Long, Integer> heights, int x, int z, BlockPos openAround, int open) {
      if (Math.abs(x - openAround.getX()) <= open && Math.abs(z - openAround.getZ()) <= open) {
         return openAround.getY();
      }

      return heights.computeIfAbsent(key(x, z), k -> level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1);
   }

   private static float heuristic(int x, int z, BlockPos to) {
      int dx = Math.abs(x - to.getX());
      int dz = Math.abs(z - to.getZ());
      return Math.max(dx, dz) + 0.41F * Math.min(dx, dz);
   }

   private static long key(int x, int z) {
      return (long)x << 32 | z & 0xFFFFFFFFL;
   }
}

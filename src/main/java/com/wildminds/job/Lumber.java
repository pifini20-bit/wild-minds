package com.wildminds.job;

import com.wildminds.Config;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * The lumberjack's trees. It fells only trees that grew: a trunk on soil, with leaves the world grew (not leaves
 * someone placed) round its top, and no planks, doors, stairs or slabs touching its logs; a log house is never one.
 * Felled, its logs are the village's wood (four planks' worth each), its leaves fall as leaves do, and a sapling of its
 * kind is planted where it stood.
 */
public final class Lumber {
   /** How far from its chopping block it looks for a tree (blocks). */
   static final int REACH = 20;
   static final int MOST_LOGS = 48;

   /** A tree: where its trunk stands, and its logs, lowest first. */
   public record Tree(BlockPos base, Block log, List<BlockPos> logs) {
   }

   private Lumber() {
   }

   public static boolean on() {
      return Config.get.jobs.fellTrees;
   }

   /** The nearest tree that grew, near {@code site}; null if none. */
   public static @Nullable Tree find(ServerLevel level, BlockPos site) {
      List<Tree> found = new ArrayList<>();
      for (int dx = -REACH; dx <= REACH; dx++) {
         for (int dz = -REACH; dz <= REACH; dz++) {
            int x = site.getX() + dx;
            int z = site.getZ() + dz;
            if (!level.isLoaded(new BlockPos(x, site.getY(), z))) {
               continue;
            }

            // (the top of a trunk near its own height: what stands far above, a cliff or a floor overhead, is no matter)
            int column = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, site.getY() + 24);
            BlockPos top = null;
            for (int y = column; y >= site.getY() - 6 && top == null; y--) {
               BlockPos p = new BlockPos(x, y, z);
               if (level.getBlockState(p).is(BlockTags.LOGS) && !level.getBlockState(p.above()).is(BlockTags.LOGS)) {
                  top = p;
               }
            }

            if (top == null) {
               continue;
            }

            Tree t = tree(level, top);
            if (t != null && Math.abs(t.base.getY() - site.getY()) <= 6) {
               found.add(t);
            }
         }
      }

      return found.stream().min(Comparator.comparingDouble(t -> t.base.distSqr(site))).orElse(null);
   }

   /** The tree whose topmost log is at {@code top}, if it is one that grew; else null. */
   public static @Nullable Tree tree(ServerLevel level, BlockPos top) {
      BlockState state = level.getBlockState(top);
      if (!state.is(BlockTags.LOGS)) {
         return null;
      }

      // leaves the world grew, round its top
      int leaves = 0;
      for (BlockPos p : BlockPos.betweenClosed(top.offset(-2, -1, -2), top.offset(2, 2, 2))) {
         BlockState s = level.getBlockState(p);
         if (s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT)) {
            leaves++;
         }
      }

      if (leaves < 4) {
         return null;
      }

      // down its trunk, to soil
      Block log = state.getBlock();
      BlockPos base = top;
      while (level.getBlockState(base.below()).is(log) && top.getY() - base.getY() < 32) {
         base = base.below();
      }

      if (!level.getBlockState(base.below()).is(BlockTags.DIRT)) {
         return null;
      }

      // its logs: those of its kind joined to it, near its trunk; none touching anything built
      List<BlockPos> logs = new ArrayList<>();
      Set<BlockPos> seen = new HashSet<>();
      Deque<BlockPos> todo = new ArrayDeque<>();
      todo.add(base);
      seen.add(base);
      while (!todo.isEmpty()) {
         BlockPos p = todo.poll();
         logs.add(p);
         if (logs.size() > MOST_LOGS) {
            return null;
         }

         for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
            BlockState s = level.getBlockState(q);
            if (s.is(BlockTags.PLANKS) || s.is(BlockTags.DOORS) || s.is(BlockTags.WOODEN_STAIRS) || s.is(BlockTags.WOODEN_SLABS)) {
               return null;
            }

            BlockPos k = q.immutable();
            if (s.is(log) && !seen.contains(k) && Math.abs(k.getX() - base.getX()) <= 5 && Math.abs(k.getZ() - base.getZ()) <= 5 && k.getY() >= base.getY()) {
               seen.add(k);
               todo.add(k);
            }
         }
      }

      logs.sort(Comparator.comparingInt(BlockPos::getY));
      return new Tree(base, log, logs);
   }

   /** Whether {@code t} still stands (its lowest log there). */
   static boolean standing(ServerLevel level, Tree t) {
      return level.getBlockState(t.base).is(t.log);
   }

   /** One log of {@code t} falls (gone; no drop: its wood is counted); true if it was there. */
   static boolean fell(ServerLevel level, BlockPos log, Block kind) {
      if (!level.getBlockState(log).is(kind)) {
         return false;
      }

      level.destroyBlock(log, false);
      return true;
   }

   /** Plants a sapling of {@code t}'s kind where it stood, if one will grow there. */
   static void replant(ServerLevel level, Tree t) {
      Identifier id = BuiltInRegistries.BLOCK.getKey(t.log);
      String path = id.getPath();
      String sapling = path.equals("mangrove_log") ? "mangrove_propagule" : path.endsWith("_log") ? path.substring(0, path.length() - 4) + "_sapling" : null;
      if (sapling == null) {
         return;
      }

      Block plant = BuiltInRegistries.BLOCK.getOptional(id.withPath(sapling)).orElse(Blocks.OAK_SAPLING);
      BlockState s = plant.defaultBlockState();
      if (level.getBlockState(t.base).isAir() && s.canSurvive(level, t.base)) {
         level.setBlock(t.base, s, 3);
         level.playSound(null, t.base, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
      }
   }
}

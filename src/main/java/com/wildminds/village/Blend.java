package com.wildminds.village;

import com.wildminds.Config;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * What villages build, and the landmarks, camps and ruins about them, settled into the land as if they had always stood
 * there, not set down on it.
 * <ul>
 * <li>Before: trees standing where it goes are felled whole (not cut through, their crowns left hanging).</li>
 * <li>Its footing is carried down to the ground in the land's own earth and stone (sand and sandstone in the desert),
 * wherever the ground falls away under it (not over a ruin's crypt).</li>
 * <li>The ground about it is sloped to meet it: built up where it falls away, cut down where it rises, easing back to the
 * land's own lie a few blocks out; the land's own top (grass, sand, podzol...) laid over what is built up. Only the
 * land's own earth and stone is touched, never a road, a wall or a field.</li>
 * <li>Its ground (the grass of a yard, a camp's floor) is the land's: sand in a desert.</li>
 * <li>The land's own plants grow about it: grass and flowers on the plains, ferns and podzol in the taiga, dry grass and
 * dead bushes in the desert, tall grass on the savanna; a bush or two against its walls; snow lies on it and about it
 * where snow falls.</li>
 * <li>A ruin is weathered: its stone mossy and cracked, vines up its walls (where vines grow); a landmark a little mossy.</li>
 * </ul>
 */
public final class Blend {
   /** What is set down: how far about it the ground is sloped, and how it weathers. */
   public enum Kind {
      HOUSE(3, 0.0F),
      CAMP(4, 0.0F),
      LANDMARK(3, 0.12F),
      RUIN(5, 0.35F);

      final int margin;
      final float age;

      Kind(int margin, float age) {
         this.margin = margin;
         this.age = age;
      }
   }

   /** The land's kind of place, for its soil and plants. */
   enum Climate {
      TEMPERATE,
      FOREST,
      TAIGA,
      SNOWY,
      DESERT,
      BADLANDS,
      SAVANNA,
      JUNGLE,
      SWAMP,
      MUSHROOM
   }

   /** The land's soil about here: its top, what lies under the top, and below that. */
   record Soil(BlockState top, BlockState under, BlockState deep, Climate climate) {
   }

   private Blend() {
   }

   public static boolean on() {
      return Config.get.villages.blend;
   }

   // ---- before

   /**
    * Trees standing in {@code box} (or leaning into it), felled whole: trunk and crown; and where a hillside rises over its
    * ground layer, the hill cut back to it (the land's own earth and stone only).
    */
   public static void clear(ServerLevel level, BoundingBox box, int groundY) {
      BlockPos.MutableBlockPos cut = new BlockPos.MutableBlockPos();
      for (int x = box.minX(); x <= box.maxX(); x++) {
         for (int z = box.minZ(); z <= box.maxZ(); z++) {
            for (int y = groundY + 1; y <= box.maxY() + 2; y++) {
               BlockState s = level.getBlockState(cut.set(x, y, z));
               if (earth(s) || wild(s)) {
                  level.setBlock(cut, Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }

      Set<BlockPos> seen = new HashSet<>();
      ArrayDeque<BlockPos> todo = new ArrayDeque<>();
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int x = box.minX() - 1; x <= box.maxX() + 1; x++) {
         for (int z = box.minZ() - 1; z <= box.maxZ() + 1; z++) {
            for (int y = groundY - 1; y <= box.maxY() + 8; y++) {
               BlockState s = level.getBlockState(m.set(x, y, z));
               boolean inside = x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ();
               if (s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES) && natural(level, m, s) || inside && y > groundY && wild(s)) {
                  BlockPos p = m.immutable();
                  if (seen.add(p)) {
                     todo.add(p);
                  }
               }
            }
         }
      }

      // (each tree whole: its logs and its own leaves, not a hedge someone planted)
      int felled = 0;
      while (!todo.isEmpty() && felled < 1200) {
         BlockPos p = todo.poll();
         BlockState s = level.getBlockState(p);
         if (!(s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) && !s.getValueOrElse(LeavesBlock.PERSISTENT, true) || wild(s))) {
            continue;
         }

         level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
         felled++;
         if (!s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES)) {
            continue;
         }

         for (Direction d : Direction.values()) {
            BlockPos n = p.relative(d);
            if (n.getY() >= groundY && Math.abs(n.getX() - box.getCenter().getX()) < box.getXSpan() / 2 + 12
               && Math.abs(n.getZ() - box.getCenter().getZ()) < box.getZSpan() / 2 + 12 && seen.add(n)) {
               BlockState ns = level.getBlockState(n);
               if (ns.is(BlockTags.LOGS) || ns.is(BlockTags.LEAVES) && !ns.getValueOrElse(LeavesBlock.PERSISTENT, true)) {
                  todo.add(n);
               }
            }
         }
      }
   }

   /** A log of a tree (not of something built): with natural leaves near its top. */
   static boolean natural(ServerLevel level, BlockPos p, BlockState s) {
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int dy = 0; dy <= 8; dy++) {
         BlockState up = level.getBlockState(m.set(p.getX(), p.getY() + dy, p.getZ()));
         if (up.is(BlockTags.LEAVES)) {
            return !up.getValueOrElse(LeavesBlock.PERSISTENT, true);
         }

         if (!up.is(BlockTags.LOGS)) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
               BlockState side = level.getBlockState(m.set(p.getX(), p.getY() + dy - 1, p.getZ()).move(d));
               if (side.is(BlockTags.LEAVES)) {
                  return !side.getValueOrElse(LeavesBlock.PERSISTENT, true);
               }
            }

            return false;
         }
      }

      return false;
   }

   /** Wild growth in the way: grass, flowers, bushes, vines, snow lying. */
   static boolean wild(BlockState s) {
      return !s.isAir() && s.getFluidState().isEmpty() && (s.canBeReplaced() || s.is(BlockTags.FLOWERS) || s.is(Blocks.SWEET_BERRY_BUSH)
         || s.is(Blocks.BUSH) || s.is(Blocks.FIREFLY_BUSH) || s.is(Blocks.SNOW));
   }

   // ---- after

   /**
    * {@code box} (set down with its ground layer at {@code groundY}) settled into the land: footing, ground, soil, plants,
    * snow and age. {@code hollow}: columns (x, z) with something of its own below its ground layer (a crypt), left as they are.
    */
   public static void settle(ServerLevel level, BoundingBox box, int groundY, Kind kind, Predicate<Long> hollow, RandomSource r) {
      Soil soil = soil(level, box, groundY);
      footing(level, box, groundY, soil, hollow);
      ground(level, box, groundY, soil, r);
      Map<Long, Integer> sloped = slope(level, box, groundY, soil, kind.margin);
      grow(level, box, groundY, soil, kind, sloped, r);
      if (kind.age > 0.0F) {
         age(level, box, soil, kind.age, r);
      }

      if (soil.climate == Climate.SNOWY) {
         snow(level, box, groundY, kind.margin + 2, r);
      }
   }

   /** The land's kind of place at {@code pos}. */
   static Climate climate(ServerLevel level, BlockPos pos) {
      Holder<Biome> b = level.getBiome(pos);
      if (b.is(BiomeTags.IS_BADLANDS)) {
         return Climate.BADLANDS;
      }

      if (b.is(Biomes.DESERT) || b.is(BiomeTags.IS_BEACH) && !b.value().coldEnoughToSnow(pos, level.getSeaLevel())) {
         return Climate.DESERT;
      }

      if (b.is(Biomes.MUSHROOM_FIELDS)) {
         return Climate.MUSHROOM;
      }

      if (b.value().coldEnoughToSnow(pos, level.getSeaLevel())) {
         return Climate.SNOWY;
      }

      if (b.is(BiomeTags.IS_TAIGA)) {
         return Climate.TAIGA;
      }

      if (b.is(BiomeTags.IS_SAVANNA)) {
         return Climate.SAVANNA;
      }

      if (b.is(BiomeTags.IS_JUNGLE)) {
         return Climate.JUNGLE;
      }

      if (b.is(Biomes.SWAMP) || b.is(Biomes.MANGROVE_SWAMP)) {
         return Climate.SWAMP;
      }

      return b.is(BiomeTags.IS_FOREST) ? Climate.FOREST : Climate.TEMPERATE;
   }

   /** The land's soil about {@code box}: the top most common about it, and what lies under that. */
   static Soil soil(ServerLevel level, BoundingBox box, int groundY) {
      Climate climate = climate(level, new BlockPos(box.getCenter().getX(), groundY + 1, box.getCenter().getZ()));
      Map<Block, Integer> tops = new HashMap<>();
      int rx = box.getXSpan() / 2 + 5;
      int rz = box.getZSpan() / 2 + 5;
      for (int i = 0; i < 24; i++) {
         double a = Math.PI * 2.0 * i / 24.0;
         int x = box.getCenter().getX() + (int)Math.round(Math.cos(a) * rx);
         int z = box.getCenter().getZ() + (int)Math.round(Math.sin(a) * rz);
         int h = surface(level, x, z, groundY);
         if (h != Integer.MIN_VALUE) {
            BlockState s = level.getBlockState(new BlockPos(x, h, z));
            if (top(s)) {
               tops.merge(s.getBlock(), 1, Integer::sum);
            }
         }
      }

      Block top = tops.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(switch (climate) {
         case DESERT -> Blocks.SAND;
         case BADLANDS -> Blocks.RED_SAND;
         case MUSHROOM -> Blocks.MYCELIUM;
         case TAIGA -> Blocks.PODZOL;
         default -> Blocks.GRASS_BLOCK;
      });
      if (top == Blocks.SAND) {
         return new Soil(Blocks.SAND.defaultBlockState(), Blocks.SAND.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState(), climate);
      }

      if (top == Blocks.RED_SAND) {
         return new Soil(Blocks.RED_SAND.defaultBlockState(), Blocks.RED_SAND.defaultBlockState(), Blocks.TERRACOTTA.defaultBlockState(), climate);
      }

      if (top == Blocks.SNOW_BLOCK) {
         return new Soil(Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(), Blocks.STONE.defaultBlockState(), climate);
      }

      if (top == Blocks.GRAVEL) {
         return new Soil(Blocks.GRAVEL.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.STONE.defaultBlockState(), climate);
      }

      return new Soil(top.defaultBlockState(), Blocks.DIRT.defaultBlockState(), Blocks.STONE.defaultBlockState(), climate);
   }

   /** A block the land is topped with. */
   static boolean top(BlockState s) {
      return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM) || s.is(Blocks.SAND) || s.is(Blocks.RED_SAND)
         || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.GRAVEL) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.MUD);
   }

   /** The land's own ground: earth, sand, stone, snow, gravel, clay, terracotta (not a road, a wall or a field). */
   static boolean earth(BlockState s) {
      // (the game's dirt tag no longer holds grass, podzol and the like: its substrate tag does)
      return top(s) || s.is(BlockTags.SUBSTRATE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.GRAVEL)
         || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.CLAY)
         || s.is(Blocks.CALCITE);
   }

   /** What lies loose on the ground or grows from it (may be cleared, or lost when the ground is cut). */
   static boolean loose(BlockState s) {
      return s.isAir() || wild(s) || s.is(BlockTags.LEAVES) && !s.getValueOrElse(LeavesBlock.PERSISTENT, true);
   }

   /** The top of the land's own ground at ({@code x}, {@code z}), near {@code near}; MIN_VALUE if none (water, a building, a cliff). */
   static int surface(ServerLevel level, int x, int z, int near) {
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int y = near + 14; y >= near - 14; y--) {
         BlockState s = level.getBlockState(m.set(x, y, z));
         if (loose(s) || s.is(BlockTags.LOGS)) {
            continue;
         }

         return earth(s) && s.getFluidState().isEmpty() ? y : Integer.MIN_VALUE;
      }

      return Integer.MIN_VALUE;
   }

   /** Its footing carried down to the ground, in earth (stone deeper), wherever the ground falls away under it. */
   static void footing(ServerLevel level, BoundingBox box, int groundY, Soil soil, Predicate<Long> hollow) {
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int x = box.minX(); x <= box.maxX(); x++) {
         for (int z = box.minZ(); z <= box.maxZ(); z++) {
            if (hollow.test(BlockPos.asLong(x, 0, z))) {
               continue;
            }

            BlockState floor = level.getBlockState(m.set(x, groundY, z));
            if (floor.isAir() || loose(floor)) {
               continue;
            }

            // (down to the ground, if there is ground so near: never a pillar into the void)
            int bottom = Integer.MIN_VALUE;
            for (int y = groundY - 1; y >= Math.max(level.getMinY() + 1, groundY - 16); y--) {
               BlockState s = level.getBlockState(m.set(x, y, z));
               if (!loose(s) && s.getFluidState().isEmpty() && !s.is(BlockTags.LOGS)) {
                  bottom = y;
                  break;
               }
            }

            if (bottom == Integer.MIN_VALUE) {
               continue;
            }

            for (int y = groundY - 1; y > bottom; y--) {
               level.setBlock(m.set(x, y, z), groundY - y <= 3 ? soil.under : soil.deep, 2);
            }
         }
      }
   }

   /**
    * Its own ground (a yard's grass, a camp's floor) the land's: sand where the land is sand, and the like; and its edges
    * ragged, the land's own top showing through, so it has no hard rim.
    */
   static void ground(ServerLevel level, BoundingBox box, int groundY, Soil soil, RandomSource r) {
      boolean green = soil.top.is(Blocks.GRASS_BLOCK) || soil.top.is(Blocks.PODZOL) || soil.top.is(Blocks.COARSE_DIRT);
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int x = box.minX(); x <= box.maxX(); x++) {
         for (int z = box.minZ(); z <= box.maxZ(); z++) {
            BlockState s = level.getBlockState(m.set(x, groundY, z));
            if (!loose(level.getBlockState(m.above())) || !(top(s) || s.is(BlockTags.DIRT) || s.is(Blocks.GRAVEL) || s.is(BlockTags.SAND)) || s.is(soil.top.getBlock())) {
               continue;
            }

            int e = Math.min(Math.min(x - box.minX(), box.maxX() - x), Math.min(z - box.minZ(), box.maxZ() - z));
            boolean foreign = !green && (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.MOSS_BLOCK));
            if (foreign || r.nextFloat() < (e == 0 ? 0.65F : e == 1 ? 0.35F : e == 2 ? 0.12F : 0.0F)) {
               level.setBlock(m, soil.top, 2);
            }
         }
      }
   }

   /**
    * The ground about it sloped to meet it, {@code margin} blocks out: built up where it falls away, cut down where it
    * rises, easing back to the land's own lie. Its heights, by column (to plant on).
    */
   static Map<Long, Integer> slope(ServerLevel level, BoundingBox box, int groundY, Soil soil, int margin) {
      Map<Long, Integer> out = new HashMap<>();
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int x = box.minX() - margin; x <= box.maxX() + margin; x++) {
         for (int z = box.minZ() - margin; z <= box.maxZ() + margin; z++) {
            int dx = x < box.minX() ? box.minX() - x : x > box.maxX() ? x - box.maxX() : 0;
            int dz = z < box.minZ() ? box.minZ() - z : z > box.maxZ() ? z - box.maxZ() : 0;
            int d = Math.max(dx, dz);
            if (d == 0) {
               continue;
            }

            int h = surface(level, x, z, groundY);
            if (h == Integer.MIN_VALUE || Math.abs(h - groundY) > 12) {
               continue;
            }

            double f = (double)d / (margin + 1);
            f = f * f * (3.0 - 2.0 * f);
            int t = groundY + (int)Math.round((h - groundY) * f);
            if (t == h) {
               out.put(BlockPos.asLong(x, 0, z), h);
               continue;
            }

            // (nothing of anyone's in the way: only the land's own ground, and what grows on it)
            boolean free = true;
            for (int y = Math.min(h, t) + 1; y <= Math.max(h, t) + 2 && free; y++) {
               BlockState s = level.getBlockState(m.set(x, y, z));
               free = loose(s) || earth(s);
            }

            if (!free) {
               continue;
            }

            BlockState was = level.getBlockState(m.set(x, h, z));
            BlockState top = top(was) ? was : soil.top;
            if (t < h) {
               for (int y = h + 2; y > t; y--) {
                  BlockState s = level.getBlockState(m.set(x, y, z));
                  if (loose(s) || earth(s)) {
                     level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                  }
               }
            } else {
               BlockState above = level.getBlockState(m.set(x, h + 1, z));
               if (wild(above)) {
                  level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
               }

               for (int y = h; y < t; y++) {
                  level.setBlock(m.set(x, y, z), t - y <= 3 ? soil.under : soil.deep, 2);
               }
            }

            level.setBlock(m.set(x, t, z), top, 2);
            out.put(BlockPos.asLong(x, 0, z), t);
         }
      }

      return out;
   }

   /** The land's own plants about it, and a bush or two against it. */
   static void grow(ServerLevel level, BoundingBox box, int groundY, Soil soil, Kind kind, Map<Long, Integer> sloped, RandomSource r) {
      int reach = kind.margin + 2;
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int x = box.minX() - reach; x <= box.maxX() + reach; x++) {
         for (int z = box.minZ() - reach; z <= box.maxZ() + reach; z++) {
            int dx = x < box.minX() ? box.minX() - x : x > box.maxX() ? x - box.maxX() : 0;
            int dz = z < box.minZ() ? box.minZ() - z : z > box.maxZ() ? z - box.maxZ() : 0;
            int d = Math.max(dx, dz);
            if (d == 0) {
               continue;
            }

            Integer known = sloped.get(BlockPos.asLong(x, 0, z));
            int h = known != null ? known : surface(level, x, z, groundY);
            if (h == Integer.MIN_VALUE) {
               continue;
            }

            BlockPos at = new BlockPos(x, h + 1, z);
            BlockState ground = level.getBlockState(at.below());
            if (!level.getBlockState(at).isAir() || !top(ground)) {
               continue;
            }

            // (now and then the ground itself: podzol in the taiga, coarse earth on the savanna)
            if (soil.climate == Climate.TAIGA && ground.is(Blocks.GRASS_BLOCK) && r.nextFloat() < 0.18F) {
               level.setBlock(at.below(), Blocks.PODZOL.defaultBlockState(), 2);
            } else if (soil.climate == Climate.SAVANNA && ground.is(Blocks.GRASS_BLOCK) && r.nextFloat() < 0.08F) {
               level.setBlock(at.below(), Blocks.COARSE_DIRT.defaultBlockState(), 2);
            }

            if (d <= 2 && kind != Kind.CAMP && r.nextFloat() < 0.06F) {
               BlockState bush = bush(soil.climate);
               if (bush != null && bush.canSurvive(level, at)) {
                  level.setBlock(at, bush, 2);
                  continue;
               }
            }

            plant(level, at, soil.climate, r);
         }
      }
   }

   /** A bush to stand against a wall: leaves of the land's trees (kept), or a bush. */
   static BlockState bush(Climate c) {
      return switch (c) {
         case TAIGA, SNOWY -> Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
         case SAVANNA -> Blocks.ACACIA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
         case JUNGLE -> Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
         case FOREST -> Blocks.BIRCH_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
         case TEMPERATE, SWAMP -> Blocks.BUSH.defaultBlockState();
         default -> null;
      };
   }

   /** One of the land's plants at {@code at}, by chance (most places, none). */
   static void plant(ServerLevel level, BlockPos at, Climate c, RandomSource r) {
      float f = r.nextFloat();
      BlockState p = switch (c) {
         case TEMPERATE -> f < 0.28F ? Blocks.SHORT_GRASS.defaultBlockState() : f < 0.31F ? Blocks.TALL_GRASS.defaultBlockState() : f < 0.36F
            ? flower(r) : f < 0.38F ? Blocks.WILDFLOWERS.defaultBlockState() : null;
         case FOREST -> f < 0.22F ? Blocks.SHORT_GRASS.defaultBlockState() : f < 0.28F ? Blocks.FERN.defaultBlockState() : f < 0.34F
            ? Blocks.LEAF_LITTER.defaultBlockState() : f < 0.36F ? flower(r) : null;
         case TAIGA -> f < 0.16F ? Blocks.FERN.defaultBlockState() : f < 0.19F ? Blocks.LARGE_FERN.defaultBlockState() : f < 0.21F
            ? Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 2) : f < 0.30F ? Blocks.SHORT_GRASS.defaultBlockState()
            : f < 0.31F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : null;
         case SNOWY -> null;
         case DESERT, BADLANDS -> f < 0.04F ? Blocks.DEAD_BUSH.defaultBlockState() : f < 0.10F ? Blocks.SHORT_DRY_GRASS.defaultBlockState() : null;
         case SAVANNA -> f < 0.26F ? Blocks.SHORT_GRASS.defaultBlockState() : f < 0.34F ? Blocks.TALL_GRASS.defaultBlockState() : f < 0.40F
            ? Blocks.SHORT_DRY_GRASS.defaultBlockState() : null;
         case JUNGLE -> f < 0.28F ? Blocks.SHORT_GRASS.defaultBlockState() : f < 0.40F ? Blocks.FERN.defaultBlockState() : null;
         case SWAMP -> f < 0.26F ? Blocks.SHORT_GRASS.defaultBlockState() : f < 0.29F ? Blocks.BLUE_ORCHID.defaultBlockState() : null;
         case MUSHROOM -> f < 0.02F ? Blocks.RED_MUSHROOM.defaultBlockState() : f < 0.04F ? Blocks.BROWN_MUSHROOM.defaultBlockState() : null;
      };
      if (p == null || !p.canSurvive(level, at)) {
         return;
      }

      if (p.getBlock() instanceof DoublePlantBlock) {
         if (!level.getBlockState(at.above()).isAir()) {
            return;
         }

         level.setBlock(at, p.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), 2);
         level.setBlock(at.above(), p.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 2);
      } else {
         level.setBlock(at, p, 2);
      }
   }

   static BlockState flower(RandomSource r) {
      Block[] f = {Blocks.DANDELION, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET, Blocks.CORNFLOWER};
      return f[r.nextInt(f.length)].defaultBlockState();
   }

   /** Snow lying on it and on the ground about it, as it does on everything where snow falls. */
   static void snow(ServerLevel level, BoundingBox box, int groundY, int reach, RandomSource r) {
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int x = box.minX() - reach; x <= box.maxX() + reach; x++) {
         for (int z = box.minZ() - reach; z <= box.maxZ() + reach; z++) {
            for (int y = Math.max(box.maxY() + 2, groundY + 16); y >= groundY - 14; y--) {
               BlockState s = level.getBlockState(m.set(x, y, z));
               if (s.isAir()) {
                  continue;
               }

               if (s.is(Blocks.SNOW) || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES)) {
                  break;
               }

               BlockPos above = m.above();
               if (s.isFaceSturdy(level, m, Direction.UP) && level.getBlockState(above).isAir() && r.nextFloat() < 0.85F
                  && Blocks.SNOW.defaultBlockState().canSurvive(level, above)) {
                  level.setBlock(above, Blocks.SNOW.defaultBlockState(), 2);
                  if (s.hasProperty(BlockStateProperties.SNOWY)) {
                     level.setBlock(m, s.setValue(BlockStateProperties.SNOWY, true), 2);
                  }
               }

               break;
            }
         }
      }
   }

   /** Weathered: its stone mossy and cracked ({@code age} of it), vines on its walls where vines grow. */
   static void age(ServerLevel level, BoundingBox box, Soil soil, float age, RandomSource r) {
      boolean damp = soil.climate != Climate.DESERT && soil.climate != Climate.BADLANDS && soil.climate != Climate.SNOWY;
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
         BlockState s = level.getBlockState(p);
         if (s.isAir()) {
            if (damp && r.nextFloat() < age * 0.15F) {
               vine(level, p.immutable());
            }

            continue;
         }

         Block aged = aged(s.getBlock(), damp, r);
         if (aged != null && r.nextFloat() < age) {
            level.setBlock(p, aged.withPropertiesOf(s), 2);
         }
      }
   }

   static Block aged(Block b, boolean damp, RandomSource r) {
      if (b == Blocks.STONE_BRICKS) {
         return damp && r.nextBoolean() ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS;
      }

      if (b == Blocks.DEEPSLATE_BRICKS) {
         return Blocks.CRACKED_DEEPSLATE_BRICKS;
      }

      if (b == Blocks.DEEPSLATE_TILES) {
         return Blocks.CRACKED_DEEPSLATE_TILES;
      }

      if (!damp) {
         return null;
      }

      if (b == Blocks.COBBLESTONE) {
         return Blocks.MOSSY_COBBLESTONE;
      }

      if (b == Blocks.COBBLESTONE_STAIRS) {
         return Blocks.MOSSY_COBBLESTONE_STAIRS;
      }

      if (b == Blocks.COBBLESTONE_SLAB) {
         return Blocks.MOSSY_COBBLESTONE_SLAB;
      }

      if (b == Blocks.COBBLESTONE_WALL) {
         return Blocks.MOSSY_COBBLESTONE_WALL;
      }

      if (b == Blocks.STONE_BRICK_STAIRS) {
         return Blocks.MOSSY_STONE_BRICK_STAIRS;
      }

      if (b == Blocks.STONE_BRICK_SLAB) {
         return Blocks.MOSSY_STONE_BRICK_SLAB;
      }

      return b == Blocks.STONE_BRICK_WALL ? Blocks.MOSSY_STONE_BRICK_WALL : null;
   }

   /** A vine at {@code p}, on whichever wall beside it will hold one. */
   static void vine(ServerLevel level, BlockPos p) {
      for (Direction d : Direction.Plane.HORIZONTAL) {
         BlockPos wall = p.relative(d);
         if (level.getBlockState(wall).isFaceSturdy(level, wall, d.getOpposite())) {
            BlockState v = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(d), true);
            if (v.canSurvive(level, p)) {
               level.setBlock(p, v, 2);
            }

            return;
         }
      }
   }
}

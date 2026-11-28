package com.wildminds.village;

import com.wildminds.Config;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/**
 * The kingdoms' lands: each kingdom holds a country of its own, whole, as a kingdom on a map does, not a scatter of every
 * patch of its kind of land across the world. The world is laid out in heartlands (a point in each cell of a grid, put
 * somewhere in it by the world's seed), and each place belongs to the heartland nearest it, the borders between them
 * bent by a slow noise as rivers and hills bend borders. A heartland is the kingdom whose villages its land mostly grows
 * (sampled over it: plains Aldermere's, taiga Thornwald's, snow Whitecrest's, desert Sunreach's, savanna Ambervale's);
 * neighbouring heartlands of one kingdom are one country. A settlement founded is of the country it stands in, whatever
 * its own patch of land: a desert village in Aldermere's country is Aldermere's (it builds as the land about it does).
 * The same world gives the same countries every time. {@code villages.kingdomSize} makes the heartlands bigger or smaller.
 */
public final class Regions {
   /** Blocks across a heartland (before {@code villages.kingdomSize}). */
   static final int CELL = 2048;
   /** How much each kingdom's land counts in a heartland's vote (by the kingdoms' order): the rarer kinds of land more. */
   static final double[] WEIGHT = {1.0, 1.6, 1.8, 1.9, 1.9};
   /** Each heartland's kingdom, by world seed and cell (worked out once). */
   private static final Map<Long, Realm.Kingdom> HEARTS = new ConcurrentHashMap<>();

   private Regions() {
   }

   public static boolean on() {
      return Config.get.villages.kingdomRegions;
   }

   static int size() {
      return Math.max(256, (int)Math.round(CELL * Config.get.villages.kingdomSize));
   }

   /** The kingdom whose country {@code pos} is in. */
   public static Realm.Kingdom at(ServerLevel level, BlockPos pos) {
      return at(level, pos.getX(), pos.getZ());
   }

   /** The kingdom whose country ({@code x}, {@code z}) is in. */
   public static Realm.Kingdom at(ServerLevel level, int x, int z) {
      long seed = level.getSeed();
      int size = size();
      // (the borders bent: the place looked up a little way off, by two octaves of a slow noise)
      double wx = x + size * (0.22 * noise(seed, x, z, size / 2.0, 1) + 0.08 * noise(seed, x, z, size / 5.0, 3));
      double wz = z + size * (0.22 * noise(seed, x, z, size / 2.0, 2) + 0.08 * noise(seed, x, z, size / 5.0, 4));
      int cx = Math.floorDiv((int)Math.floor(wx), size);
      int cz = Math.floorDiv((int)Math.floor(wz), size);
      int bx = cx;
      int bz = cz;
      double best = Double.MAX_VALUE;
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            int hx = cx + dx;
            int hz = cz + dz;
            double px = heartX(seed, hx, hz, size);
            double pz = heartZ(seed, hx, hz, size);
            double d = (px - wx) * (px - wx) + (pz - wz) * (pz - wz);
            if (d < best) {
               best = d;
               bx = hx;
               bz = hz;
            }
         }
      }

      return heart(level, bx, bz, size);
   }

   static double heartX(long seed, int cx, int cz, int size) {
      return (cx + 0.15 + 0.7 * unit(mix(seed ^ 0x48454152L, cx, cz))) * size;
   }

   static double heartZ(long seed, int cx, int cz, int size) {
      return (cz + 0.15 + 0.7 * unit(mix(seed ^ 0x54484541L, cx, cz))) * size;
   }

   /** The kingdom of heartland ({@code cx}, {@code cz}): whose villages its land mostly grows; by chance if none. */
   static Realm.Kingdom heart(ServerLevel level, int cx, int cz, int size) {
      long seed = level.getSeed();
      long key = mix(seed ^ size, cx, cz);
      Realm.Kingdom known = HEARTS.get(key);
      if (known != null) {
         return known;
      }

      int[] count = new int[Realm.Kingdom.values().length];
      double px = heartX(seed, cx, cz, size);
      double pz = heartZ(seed, cx, cz, size);
      double r = size * 0.42;
      int y = level.getSeaLevel() + 4;
      for (int i = -3; i <= 3; i++) {
         for (int j = -3; j <= 3; j++) {
            if (i * i + j * j > 10) {
               continue;
            }

            BlockPos at = new BlockPos((int)(px + i * r / 3.0), y, (int)(pz + j * r / 3.0));
            Realm.Kingdom k = of(level.getBiome(at));
            if (k != null) {
               // (the middle counts most: it's the heart of it)
               count[k.ordinal()] += i == 0 && j == 0 ? 3 : 1;
            }
         }
      }

      // (the plains are everywhere: a heartland with a good share of rarer land, taiga, snow, desert or savanna, is that
      // land's kingdom's, so every kingdom has its countries)
      int pick = -1;
      for (int k = 0; k < count.length; k++) {
         if (count[k] > 0 && (pick < 0 || count[k] * WEIGHT[k] > count[pick] * WEIGHT[pick])) {
            pick = k;
         }
      }

      Realm.Kingdom k = pick >= 0 ? Realm.Kingdom.values()[pick] : Realm.Kingdom.values()[(int)Math.floorMod(key, (long)count.length)];
      HEARTS.put(key, k);
      return k;
   }

   /** The kingdom whose kind of village {@code b} grows, or null (sea, mountain peaks, jungle and the like). */
   public static Realm.@Nullable Kingdom of(Holder<Biome> b) {
      if (b.is(BiomeTags.HAS_VILLAGE_DESERT)) {
         return Realm.Kingdom.SUNREACH;
      }

      if (b.is(BiomeTags.HAS_VILLAGE_SAVANNA)) {
         return Realm.Kingdom.AMBERVALE;
      }

      if (b.is(BiomeTags.HAS_VILLAGE_SNOWY)) {
         return Realm.Kingdom.WHITECREST;
      }

      if (b.is(BiomeTags.HAS_VILLAGE_TAIGA)) {
         return Realm.Kingdom.THORNWALD;
      }

      if (b.is(BiomeTags.HAS_VILLAGE_PLAINS)) {
         return Realm.Kingdom.ALDERMERE;
      }

      return null;
   }

   /** A smooth noise in [-1, 1] over the world, of the given scale (value noise, its corners from the seed). */
   static double noise(long seed, double x, double z, double scale, int salt) {
      double fx = x / scale;
      double fz = z / scale;
      int ix = (int)Math.floor(fx);
      int iz = (int)Math.floor(fz);
      double tx = fx - ix;
      double tz = fz - iz;
      tx = tx * tx * (3.0 - 2.0 * tx);
      tz = tz * tz * (3.0 - 2.0 * tz);
      long s = seed ^ (salt * 0x9E3779B97F4A7C15L);
      double a = unit(mix(s, ix, iz)) * 2.0 - 1.0;
      double b = unit(mix(s, ix + 1, iz)) * 2.0 - 1.0;
      double c = unit(mix(s, ix, iz + 1)) * 2.0 - 1.0;
      double d = unit(mix(s, ix + 1, iz + 1)) * 2.0 - 1.0;
      return (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * tz;
   }

   static long mix(long seed, int x, int z) {
      long h = seed ^ (x * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
      h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
      h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
      return h ^ (h >>> 33);
   }

   static double unit(long h) {
      return (h >>> 11) * 0x1.0p-53;
   }

   /** Tests: what was worked out forgotten (the settings changed). */
   public static void forget() {
      HEARTS.clear();
   }
}

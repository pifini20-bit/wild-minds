package com.wildminds.village;

import com.wildminds.Config;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import org.jspecify.annotations.Nullable;

/**
 * The realm's pyramid: a settlement rises only on what is beneath it.
 * <ul>
 * <li>Farms are the foundation: a hamlet becomes a village with two farms, a town wants three, a city four (its homesteads,
 * and its farmers' own plots). No farms, no village.</li>
 * <li>A town wants settlements of its kingdom about it to trade with (two, within a thousand blocks); a city wants towns
 * about it (two, within fifteen hundred).</li>
 * <li>A kingdom has so many towns and cities at most ({@code villages.maxTowns}, {@code villages.maxCities}); one capital.</li>
 * </ul>
 * A settlement already risen is not brought down by it.
 */
public final class Pyramid {
   /** Tests only: when set, the pyramid is on or off whatever the settings say. */
   public static @Nullable Boolean ON = null;
   static final int SUPPORT = 1024;
   static final int CITY_SUPPORT = 1536;
   static final Map<String, Integer> FARMS = Map.of("village", 2, "town", 3, "city", 4);
   /** How far about its bell a settlement's farmers' plots count as its farms. */
   static final int FIELDS = 64;

   private Pyramid() {
   }

   public static boolean on() {
      return ON != null ? ON : Config.get.villages.pyramid && Realm.on();
   }

   /** How many farms the settlement about {@code bell} has: the homesteads it built, and its farmers' workstations. */
   public static int farms(ServerLevel level, BlockPos bell) {
      int n = 0;
      for (String name : Growth.built(level, bell)) {
         if (isHomestead(name)) {
            n++;
         }
      }

      n += (int)level.getPoiManager().getCountInRange(h -> h.is(PoiTypes.FARMER), bell, FIELDS, PoiManager.Occupancy.ANY);
      return n;
   }

   static boolean isHomestead(String name) {
      for (Library.Entry e : Library.every()) {
         if (e.name().equals(name)) {
            return e.kind().equals(Library.HOMESTEAD);
         }
      }

      return false;
   }

   /** How many farms a settlement of {@code rank} wants before it can rise again (a hamlet wants a village's). */
   public static int wanted(String rank) {
      return switch (rank) {
         case "", "hamlet" -> FARMS.get("village");
         case "village" -> FARMS.get("town");
         default -> FARMS.get("city") + 1;
      };
   }

   /** What {@code s} lacks to be a {@code rank} (to be said: "farms", "settlements about it"...), or null if nothing. */
   public static @Nullable String lacks(ServerLevel level, Realm.Settlement s, String rank, List<Realm.Settlement> all) {
      if (!on() || "hamlet".equals(rank) || rank.isEmpty()) {
         return null;
      }

      int farms = farms(level, s.bell());
      int want = FARMS.getOrDefault(rank, 0);
      if (farms < want) {
         return (want - farms) + " more farm" + (want - farms == 1 ? "" : "s");
      }

      if ("town".equals(rank)) {
         long about = all.stream().filter(o -> !o.id().equals(s.id()) && o.kingdom().equals(s.kingdom())
            && o.bell().distSqr(s.bell()) <= (double)SUPPORT * SUPPORT).count();
         if (about < 2) {
            return "settlements of its kingdom about it to trade with";
         }

         long towns = all.stream().filter(o -> !o.id().equals(s.id()) && o.kingdom().equals(s.kingdom()) && "town".equals(o.rank())).count();
         if (towns >= Config.get.villages.maxTowns) {
            return "a place: the kingdom has towns enough";
         }
      }

      if ("city".equals(rank)) {
         long towns = all.stream().filter(o -> !o.id().equals(s.id()) && o.kingdom().equals(s.kingdom())
            && ("town".equals(o.rank()) || "city".equals(o.rank())) && o.bell().distSqr(s.bell()) <= (double)CITY_SUPPORT * CITY_SUPPORT).count();
         if (towns < 2) {
            return "towns of its kingdom about it";
         }

         long cities = all.stream().filter(o -> !o.id().equals(s.id()) && o.kingdom().equals(s.kingdom()) && "city".equals(o.rank())).count();
         if (cities >= Config.get.villages.maxCities) {
            return "a place: the kingdom has cities enough";
         }
      }

      return null;
   }
}

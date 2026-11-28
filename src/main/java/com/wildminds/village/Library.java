package com.wildminds.village;

import com.finndog.moogs_structures.mixins.structures.StructurePoolAccessor;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import com.wildminds.Config;
import com.wildminds.WildMinds;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import org.jspecify.annotations.Nullable;

/**
 * Wild Minds' structure library: buildings made elsewhere (exported from a builder such as Bloxelizer, a structure
 * block or a schematic mod) and made into village pieces by tools/library.py, each in the five village styles
 * (data/wildminds/structure/library/STYLE/NAME.nbt), with what it is beside it (data/wildminds/library/NAME.json): a
 * home, a workshop (and its trade), a town building or a capital's; its beds, size, and where its door is.
 * <ul>
 * <li>Homes and workshops join the game's villages as they are made (their house pools, through Moog's Structure Lib's
 * template pool accessor, on footings its pillar processor carries down to the ground).</li>
 * <li>Growing villages build from it ({@link Growth}): a home for a family (one with beds enough for a couple), a
 * workshop for a trade they lack, a town building once they are a town, and a hall once they are their kingdom's
 * capital.</li>
 * </ul>
 * A datapack can add to it too (data/wildminds/library/, data/wildminds/structure/library/). Empty, everything is as
 * before.
 */
public final class Library {
   /** One building of the library. */
   public record Entry(String name, String kind, String title, List<String> styles, int weight, int beds, String trade, int[] size, BlockPos door,
      Direction front, String role) {
      /** Its template in {@code style}. */
      public Identifier template(String style) {
         return Identifier.fromNamespaceAndPath("wildminds", "library/" + style + "/" + this.name);
      }
   }

   public static final String HOME = "home";
   public static final String WORKSHOP = "workshop";
   public static final String TOWN = "town";
   public static final String CAPITAL = "capital";
   /** A farm: a farmhouse and its field (a family moves out to one; a settlement's farms feed it). */
   public static final String HOMESTEAD = "homestead";
   /** Placed by the realm (Wilds), not by villages: a landmark in a village's land, a bandit camp, a ruin over a crypt. */
   public static final String LANDMARK = "landmark";
   public static final String CAMP = "camp";
   public static final String RUIN = "ruin";
   private static volatile List<Entry> ENTRIES = List.of();
   /** Tests only: when set, only the buildings whose names it holds of are built from (the game's villages still have all). */
   public static @Nullable Predicate<String> ONLY = null;

   private Library() {
   }

   public static boolean on() {
      return Config.get.villages.library;
   }

   /** Reads the library (as a world starts, and when its data is reloaded). */
   public static void load(MinecraftServer server) {
      List<Entry> out = new ArrayList<>();
      Map<Identifier, Resource> found = server.getResourceManager().listResources("library", id -> id.getNamespace().equals("wildminds")
         && id.getPath().endsWith(".json"));
      for (Map.Entry<Identifier, Resource> e : found.entrySet()) {
         String path = e.getKey().getPath();
         String name = path.substring("library/".length(), path.length() - ".json".length());
         try (Reader r = e.getValue().openAsReader()) {
            out.add(entry(name, JsonParser.parseReader(r).getAsJsonObject()));
         } catch (Exception x) {
            WildMinds.LOGGER.warn("Wild Minds: the library's {} could not be read: {}", e.getKey(), x.toString());
         }
      }

      out.sort(java.util.Comparator.comparing(Entry::name));
      ENTRIES = List.copyOf(out);
      if (!out.isEmpty()) {
         WildMinds.LOGGER.info("Wild Minds: {} buildings in the structure library", out.size());
      }
   }

   static Entry entry(String name, JsonObject j) {
      List<String> styles = new ArrayList<>();
      for (JsonElement s : j.has("styles") ? j.getAsJsonArray("styles") : new JsonArray()) {
         styles.add(s.getAsString());
      }

      if (styles.isEmpty()) {
         styles.addAll(Workshops.STYLES);
      }

      JsonArray size = j.getAsJsonArray("size");
      JsonArray door = j.getAsJsonArray("door");
      Direction front = Direction.byName(j.has("front") ? j.get("front").getAsString() : "west");
      return new Entry(name, j.get("kind").getAsString(), j.has("title") ? j.get("title").getAsString() : name.replace('_', ' '), List.copyOf(styles),
         j.has("weight") ? j.get("weight").getAsInt() : 2, j.has("beds") ? j.get("beds").getAsInt() : 0, j.has("trade") ? j.get("trade").getAsString() : "",
         new int[] {size.get(0).getAsInt(), size.get(1).getAsInt(), size.get(2).getAsInt()},
         new BlockPos(door.get(0).getAsInt(), door.get(1).getAsInt(), door.get(2).getAsInt()), front == null || front.getAxis().isVertical() ? Direction.WEST : front,
         j.has("role") ? j.get("role").getAsString() : "");
   }

   public static List<Entry> all() {
      if (!on()) {
         return List.of();
      }

      Predicate<String> only = ONLY;
      return only == null ? ENTRIES : ENTRIES.stream().filter(e -> only.test(e.name())).toList();
   }

   /** Every building of the library, whatever the tests allow. */
   public static List<Entry> every() {
      return ENTRIES;
   }

   public static @Nullable Entry byName(String name) {
      for (Entry e : all()) {
         if (e.name().equals(name)) {
            return e;
         }
      }

      return null;
   }

   /** The library's {@code kind} of buildings made in {@code style} that {@code also} holds of. */
   public static List<Entry> of(String kind, String style, Predicate<Entry> also) {
      List<Entry> out = new ArrayList<>();
      for (Entry e : all()) {
         if (e.kind().equals(kind) && e.styles().contains(style) && also.test(e)) {
            out.add(e);
         }
      }

      return out;
   }

   /** One of {@code from}, by their weights; null if none. */
   public static @Nullable Entry pick(List<Entry> from, RandomSource r) {
      int total = 0;
      for (Entry e : from) {
         total += Math.max(1, e.weight());
      }

      if (total <= 0) {
         return null;
      }

      int n = r.nextInt(total);
      for (Entry e : from) {
         n -= Math.max(1, e.weight());
         if (n < 0) {
            return e;
         }
      }

      return null;
   }

   /** Adds the library's homes and workshops to the game's village house pools (once per world start). */
   public static void addTo(MinecraftServer server) {
      if (!on() || ENTRIES.isEmpty()) {
         return;
      }

      Registry<StructureTemplatePool> pools = server.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
      Holder<StructureProcessorList> footing = server.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST)
         .getOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, Identifier.fromNamespaceAndPath("wildminds", "footing")));
      int added = 0;
      for (String style : Workshops.STYLES) {
         StructureTemplatePool pool = pools.getValue(Identifier.withDefaultNamespace("village/" + style + "/houses"));
         if (pool == null) {
            continue;
         }

         StructurePoolAccessor access = (StructurePoolAccessor)pool;
         List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(access.moogs_structures_getRawTemplates());
         ObjectArrayList<StructurePoolElement> templates = access.moogs_structures_getTemplates();
         for (Entry e : ENTRIES) {
            if (!(e.kind().equals(HOME) || e.kind().equals(WORKSHOP) || e.kind().equals(HOMESTEAD)) || !e.styles().contains(style)) {
               continue;
            }

            String location = e.template(style).toString();
            if (raw.stream().anyMatch(p -> location.equals(Workshops.location(p.getFirst())))) {
               continue;
            }

            StructurePoolElement element = StructurePoolElement.single(location, footing).apply(StructureTemplatePool.Projection.RIGID);
            int weight = Math.max(1, e.weight());
            raw.add(Pair.of(element, weight));
            for (int i = 0; i < weight; i++) {
               templates.add(element);
            }

            added++;
         }

         access.moogs_structures_setRawTemplates(raw);
      }

      WildMinds.LOGGER.info("Wild Minds: {} buildings of the structure library added to the game's villages", added);
   }
}

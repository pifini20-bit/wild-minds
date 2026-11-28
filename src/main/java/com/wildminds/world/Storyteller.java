package com.wildminds.world;

import com.wildminds.liveengine.Seeds;
import com.wildminds.village.Realm;
import com.wildminds.worldengine.Drives;
import com.wildminds.worldengine.Representation;
import com.wildminds.worldengine.Trait;
import com.wildminds.worldengine.WorldMind;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * The World Engine's events, drawn procedurally: no two quite alike. Each is drawn from the world's seed, the time and
 * whom and where it is about, and leans on the world's temper (a wrathful world's storms last longer and thunder, its
 * bandits come more of them and led by a chief; a whimsical world's stars fall bigger and richer; a merciful world's
 * harvests come up faster): its shape (each parameter within its bounds, {@link #BOUNDS}), its kind (the herd the land
 * has, the goods its kingdom trades), a name made for it, and its lines, from a grammar. The Bard (the language model)
 * may then tell it again, within the same bounds.
 */
public final class Storyteller {
   /** Each event's parameters and their bounds (low, high): all an event's shape may be, whoever draws it. */
   public static final Map<String, Map<String, double[]>> BOUNDS = Map.of(
      Drives.STORM, Map.of("minutes", new double[] {2, 10}, "thunder", new double[] {0, 1}, "strokes", new double[] {0, 4}),
      Drives.RAID, Map.of("band", new double[] {2, 6}, "chief", new double[] {0, 1}),
      Drives.MIGRATION, Map.of("size", new double[] {3, 8}, "young", new double[] {0, 0.4}, "side", new double[] {8, 24}),
      Drives.STAR, Map.of("size", new double[] {1, 3}, "trail", new double[] {0, 3}, "richness", new double[] {0, 1}),
      Drives.HARVEST, Map.of("strength", new double[] {1, 3}, "reach", new double[] {24, 56}),
      Drives.CARAVAN, Map.of());
   /** The moments each event has a line for. */
   public static final Map<String, List<String>> MOMENTS = Map.of(
      Drives.STORM, List.of("begin"),
      Drives.RAID, List.of("begin", "cry", "won", "fled"),
      Drives.MIGRATION, List.of("begin", "gone"),
      Drives.STAR, List.of("begin", "landed"),
      Drives.HARVEST, List.of("begin", "cry", "end"),
      Drives.CARAVAN, List.of("begin"));
   /** What may pass through a land (entity ids), by its look: the first the most often. */
   static final Map<String, List<String>> HERDS = Map.of(
      "forest", List.of("minecraft:wolf", "minecraft:rabbit"),
      "hills", List.of("minecraft:llama", "minecraft:horse"),
      "savanna", List.of("minecraft:horse", "minecraft:llama", "minecraft:donkey"),
      "dry", List.of("minecraft:rabbit", "minecraft:llama"),
      "snow", List.of("minecraft:rabbit", "minecraft:wolf"),
      "plains", List.of("minecraft:horse", "minecraft:donkey", "minecraft:sheep"));
   /** What each kingdom's caravans carry. */
   static final Map<String, List<String>> CARGO = Map.of(
      "aldermere", List.of("grain", "wool", "cheese", "cider"),
      "thornwald", List.of("timber", "furs", "amber", "pitch"),
      "whitecrest", List.of("furs", "salt fish", "silver", "whale oil"),
      "sunreach", List.of("spices", "glass", "salt", "dates"),
      "ambervale", List.of("hides", "honey", "dyes", "ivory"));

   private Storyteller() {
   }

   /** The low bound of {@code key} for {@code event} (what a parameter is when nothing set it). */
   static double low(String event, String key) {
      double[] b = BOUNDS.getOrDefault(event, Map.of()).get(key);
      return b == null ? 0.0 : b[0];
   }

   /** {@code v} within {@code event}'s bounds for {@code key} (NaN: its low bound); null if there is no such parameter. */
   static @Nullable Double clamp(String event, String key, double v) {
      double[] b = BOUNDS.getOrDefault(event, Map.of()).get(key);
      if (b == null) {
         return null;
      }

      return Double.isNaN(v) ? b[0] : Mth.clamp(v, b[0], b[1]);
   }

   public static String capital(String s) {
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }

   /** Each sentence of {@code s} begun with a capital (a place or a name filled in at its start: "the wild can breathe again"). */
   static String sentences(String s) {
      StringBuilder out = new StringBuilder(s.length());
      // (a line that carries on from the one before, "...and falls to earth", is left to)
      boolean start = !s.startsWith("...");
      for (int i = 0; i < s.length(); i++) {
         char ch = s.charAt(i);
         if (start && Character.isLetter(ch)) {
            out.append(Character.toUpperCase(ch));
            start = false;
         } else {
            out.append(ch);
            if (Character.isLetter(ch)) {
               start = false;
            }
         }

         if ((ch == '.' || ch == '!' || ch == '?') && i + 1 < s.length() && s.charAt(i + 1) == ' ') {
            start = true;
         }
      }

      return out.toString();
   }

   static String pick(RandomSource r, String... options) {
      return options[r.nextInt(options.length)];
   }

   /** A value within {@code event}'s bounds for {@code key}, at {@code share} (0 to 1) of the way, wavering by {@code spread}. */
   static double within(RandomSource r, String event, String key, double share, double spread) {
      double[] b = BOUNDS.get(event).get(key);
      double at = Mth.clamp(share + (r.nextDouble() * 2.0 - 1.0) * spread, 0.0, 1.0);
      return b[0] + (b[1] - b[0]) * at;
   }

   /** The look of the land about {@code biome} (its id) at {@code at}: forest, hills, savanna, dry, snow or plains. */
   static String land(ServerLevel level, BlockPos at) {
      if (!level.hasChunk(at.getX() >> 4, at.getZ() >> 4)) {
         return "plains";
      }

      var b = level.getBiome(at);
      if (b.is(BiomeTags.IS_TAIGA) || b.is(BiomeTags.IS_FOREST)) {
         return "forest";
      }

      if (b.is(BiomeTags.IS_MOUNTAIN) || b.is(BiomeTags.IS_HILL)) {
         return "hills";
      }

      if (b.is(BiomeTags.IS_SAVANNA)) {
         return "savanna";
      }

      if (b.is(BiomeTags.HAS_VILLAGE_DESERT) || b.is(BiomeTags.IS_BADLANDS)) {
         return "dry";
      }

      if (b.is(BiomeTags.HAS_VILLAGE_SNOWY) || b.is(BiomeTags.SPAWNS_SNOW_FOXES)) {
         return "snow";
      }

      return "plains";
   }

   /** The place an event about {@code r} at {@code at} is told of: the settlement they are in, the nearest one, or the wild. */
   static String place(ServerLevel level, @Nullable Representation r, BlockPos at) {
      if (r != null && !r.settlementName().isEmpty()) {
         return r.settlementName();
      }

      if (Realm.on()) {
         Realm.Settlement best = null;
         for (Realm.Settlement s : Realm.settlements(level)) {
            if (s.bell().closerThan(at, 640.0) && (best == null || s.bell().distSqr(at) < best.bell().distSqr(at))) {
               best = s;
            }
         }

         if (best != null) {
            return best.name();
         }
      }

      return "the wild";
   }

   /** The kingdom about {@code at} (its key), for what its caravans carry; "aldermere" if none. */
   static String kingdom(ServerLevel level, BlockPos at) {
      Realm.Settlement s = Realm.on() ? Realm.at(level, at) : null;
      return s == null ? "aldermere" : s.kingdom();
   }

   /** {@code event}, about {@code r} at {@code at}, drawn now. */
   public static Telling draw(WorldMind mind, String event, @Nullable Representation r, BlockPos at) {
      ServerLevel level = mind.level();
      long now = mind.now();
      long salt = Seeds.mix(level.getSeed() ^ Seeds.mix(now / 20L) ^ event.hashCode() * 0x9E3779B97F4A7C15L
         ^ (r == null ? 0L : r.id().getLeastSignificantBits()) ^ at.asLong());
      RandomSource rand = RandomSource.create(salt);
      Telling t = new Telling(event, r == null ? null : r.id(), now, place(level, r, at));
      float wrath = mind.trait(Trait.WRATH);
      float whimsy = mind.trait(Trait.WHIMSY);
      float mercy = mind.trait(Trait.MERCY);
      switch (event) {
         case Drives.STORM -> storm(t, rand, wrath);
         case Drives.RAID -> raid(t, rand, wrath);
         case Drives.MIGRATION -> migration(t, rand, land(level, at), whimsy);
         case Drives.STAR -> star(t, rand, whimsy);
         case Drives.HARVEST -> harvest(t, rand, mercy);
         case Drives.CARAVAN -> caravan(t, rand, kingdom(level, at));
         default -> {
         }
      }

      return t;
   }

   static void storm(Telling t, RandomSource r, float wrath) {
      boolean thunder = r.nextFloat() < 0.25F + 0.6F * wrath;
      t.params.put("thunder", thunder ? 1.0 : 0.0);
      t.params.put("minutes", within(r, t.event, "minutes", 0.2 + 0.6 * wrath, 0.2));
      t.params.put("strokes", thunder ? Math.floor(within(r, t.event, "strokes", 0.25 + 0.5 * wrath, 0.25)) : 0.0);
      String adj = pick(r, "Grey", "Long", "Iron", "Bitter", "Howling", "Black", "Silver", "Weeping", "Wild", "Ashen", "Drowning", "Hollow");
      String what = thunder ? pick(r, "Tempest", "Storm", "Thunder", "Gale") : pick(r, "Rain", "Squall", "Downpour", "Drizzle", "Rains");
      t.name = "the " + adj + " " + what;
      t.lines.put("begin", thunder ? pick(r, "Thunder rolls in from far off: {name} is breaking over the land.",
         "The sky turns the colour of slate, and {name} breaks with a crack of thunder.", "Far thunder, then near: {name} comes down over {place}.",
         "The wind howls up out of nowhere. {name} has come.") : pick(r, "Dark clouds gather, and the rain begins.",
         "A grey veil of rain drifts in over {place}.", "The wind turns, and {name} sets in.", "The first fat drops fall: {name} is here."));
   }

   static void raid(Telling t, RandomSource r, float wrath) {
      t.params.put("band", Math.floor(within(r, t.event, "band", 0.25 + 0.6 * wrath, 0.2) + 0.5));
      boolean chief = r.nextFloat() < 0.25F + 0.55F * wrath;
      t.params.put("chief", chief ? 1.0 : 0.0);
      t.name = pick(r, "Wulfric", "Morra", "Brand", "Hask", "Sable", "Grimald", "Vesna", "Orrin", "Teague", "Kestrel", "Rook", "Edda") + " "
         + pick(r, "the Red", "Half-Ear", "the Grey", "Crowfoot", "the Quick", "Ironjaw", "the Lame", "Blackhand", "the Smiler", "Two-Knives");
      t.lines.put("begin", chief ? pick(r, "{name} leads the bandits of the {from} camp against {place}!", "Bandits, {name} at their head, come down on {place} from the {from}!",
         "Horns to the {from}: {name}'s band is marching on {place}!") : pick(r, "Bandits from the camp to the {from} are marching on {place}!",
         "Smoke to the {from}: the bandits are coming for {place}!", "The bandits of the {from} camp are on the march. {place} is their mark!"));
      t.lines.put("cry", chief ? pick(r, "It's {name}'s lot! Bar the doors!", "{name}! Run!", "Bandits from the {from}! {name} with them!")
         : pick(r, "Bandits! Bandits from the {from}!", "To arms! The bandits are coming!", "Bar the doors! Bandits!"));
      t.lines.put("won", pick(r, "{place} is safe: the bandits of the {from} camp are no more.", "The last of the bandits falls. {place} can breathe again.",
         "The {from} camp is broken. {place} will tell of this for years."));
      t.lines.put("fled", pick(r, "The bandits fall back to their camp. They'll be back.", "The bandits melt back to the {from}, for now.",
         "Their nerve gone, the bandits slink back to their camp."));
   }

   static void migration(Telling t, RandomSource r, String land, float whimsy) {
      t.land = HERDS.containsKey(land) ? land : "plains";
      List<String> kinds = HERDS.get(t.land);
      // (the land's own the most often; the others now and then)
      t.kind = r.nextFloat() < 0.6F ? kinds.getFirst() : kinds.get(r.nextInt(kinds.size()));
      t.params.put("size", Math.floor(within(r, t.event, "size", 0.3 + 0.5 * whimsy, 0.25) + 0.5));
      t.params.put("young", within(r, t.event, "young", 0.3, 0.3));
      t.params.put("side", within(r, t.event, "side", 0.5, 0.5));
      String colour = pick(r, "Grey", "Red", "Dun", "Silver", "Ash", "Bright", "Storm", "Dusk", "Frost", "Amber");
      String what = herdWord(t.kind);
      String part = switch (what) {
         case "pack" -> pick(r, "fang", "pelt", "howl", "eye");
         case "band" -> pick(r, "ear", "foot", "tail");
         case "flock" -> pick(r, "fleece", "horn", "wool");
         default -> pick(r, "mane", "hoof", "flank", "tail", "back");
      };
      t.name = "the " + colour + part + " " + what;
      String kind = herdOf(t.kind);
      String sound = what.equals("pack") ? "A howl" : what.equals("band") ? "A rustle in the grass" : what.equals("flock") ? "Bleating" : "Hoofbeats";
      t.lines.put("begin", pick(r, capital(kind) + " is passing, to the {dir}.", capital(kind) + " comes into sight to the {dir}: {name}.",
         "To the {dir}, " + kind + " is on the move.", sound + " to the {dir}: {name} is passing through."));
      t.lines.put("gone", pick(r, "{name} has passed on.", "{name} is gone over the rise.", "The land is quiet again: {name} has moved on."));
   }

   /** "herd", "pack" or "band", for the kind of animal {@code id}. */
   static String herdWord(String id) {
      return id.endsWith("wolf") ? "pack" : id.endsWith("rabbit") ? "band" : id.endsWith("sheep") ? "flock" : "herd";
   }

   /** "a herd of wild horses", for {@code id}. */
   static String herdOf(String id) {
      String n = id.substring(id.indexOf(':') + 1).replace('_', ' ');
      return switch (n) {
         case "horse" -> "a herd of wild horses";
         case "wolf" -> "a pack of wolves";
         case "sheep" -> "a flock of wild sheep";
         case "rabbit" -> "a band of rabbits";
         default -> "a herd of " + n + (n.endsWith("s") ? "" : "s");
      };
   }

   static void star(Telling t, RandomSource r, float whimsy) {
      t.params.put("size", Math.floor(within(r, t.event, "size", 0.2 + 0.6 * whimsy, 0.3) + 0.5));
      t.params.put("trail", (double)r.nextInt(4));
      t.params.put("richness", within(r, t.event, "richness", 0.2 + 0.6 * whimsy, 0.3));
      t.name = pick(r, "the Ember of {place}", "the " + pick(r, "Pale", "Burning", "Wandering", "Weeping", "Last", "Green", "Silver", "Lost") + " Star",
         "{place}'s Lantern", "the Stone of {place}", "the " + pick(r, "Shepherd's", "Widow's", "Smith's", "Fool's") + " Star");
      t.name = t.name.replace("{place}", t.place.equals("the wild") ? "the Wild" : t.place);
      t.lines.put("begin", pick(r, "A light streaks across the night sky...", "A star comes loose from the sky and falls, trailing fire...",
         "Overhead, a bright light tears across the stars...", "The night lights up: something is falling..."));
      t.lines.put("landed", pick(r, "...and falls to earth, to the {dir}!", "...and comes down to the {dir} with a far-off boom!",
         "...and strikes the ground to the {dir}. {name} has fallen!"));
   }

   static void harvest(Telling t, RandomSource r, float mercy) {
      t.params.put("strength", Math.floor(within(r, t.event, "strength", 0.2 + 0.6 * mercy, 0.25) + 0.5));
      t.params.put("reach", within(r, t.event, "reach", 0.5 + 0.3 * mercy, 0.25));
      t.name = "the " + pick(r, "Green", "Kind", "Golden", "Second", "Early", "Gift") + " " + pick(r, "Harvest", "Season", "Spring", "Rising");
      t.lines.put("begin", pick(r, "The land is kind to {place}: its crops are coming up fast.", "A warm wind over {place}'s fields, and the crops rise to meet it.",
         "Something in the soil of {place} has woken: the fields are greening before your eyes."));
      t.lines.put("cry", pick(r, "Look at the fields! What a harvest!", "The crops! They're coming up before our eyes!", "Get the baskets, everyone!"));
      t.lines.put("end", pick(r, "{place}'s fields stand ready for the scythe.", "{name} has come and gone, and the barns of {place} will be full."));
   }

   static void caravan(Telling t, RandomSource r, String kingdom) {
      List<String> goods = CARGO.getOrDefault(kingdom, CARGO.get("aldermere"));
      t.kind = goods.get(r.nextInt(goods.size()));
      t.lines.put("begin", pick(r, "A caravan of {kind} is on the road to {to}.", "Bells on the road: a {kind} caravan, bound for {to}.",
         "Pack donkeys laden with {kind} set out for {to}."));
   }

   // ---- told of afterwards

   /** What a villager says, asked for news, of {@code h} {@code where} ("about 60 blocks to the north-east"); null if nothing. */
   static @Nullable String news(WorldMind.Happening h, String where, long ago, boolean settled) {
      RandomSource r = RandomSource.create(h.when() ^ h.at().asLong());
      String name = h.name().isEmpty() ? null : h.name();
      return switch (h.what()) {
         case Drives.STAR -> name == null ? "Did you see the falling star? It came down " + where + ". They say there's star-iron where they land."
            : pick(r, "Did you see the falling star? " + capital(name) + ", they're calling it. It came down " + where + ".",
               capital(name) + " fell from the sky last night, " + where + ". A falling star! They say there's star-iron where they land.");
         case Drives.RAID -> {
            String who = name == null ? "Bandits" : capital(name) + "'s bandits";
            yield who + " came at us from their camp! " + (settled ? "Someone saw them off, thank goodness." : "They'll be back, mark my words.");
         }
         case Drives.MIGRATION -> capital(name == null ? h.said().replace(" passed by.", "") : name) + " went by, " + where + ". A fine sight!";
         case Drives.HARVEST -> pick(r, "Have you seen the fields? The crops came up overnight, near enough. Somebody up there likes us.",
            "What a harvest! " + (name == null ? "" : capital(name) + ", the old ones are calling it."));
         case Drives.STORM -> ago < 12000L ? (name == null ? "That storm! I've never heard thunder like it." : capital(name) + "! I've never seen weather like it.")
            : null;
         default -> null;
      };
   }

   /** What it is in a word, for the language model's persona of a villager ("a falling star (the Ember of Haybury) came down"). */
   static @Nullable String summary(WorldMind.Happening h) {
      String name = h.name().isEmpty() ? "" : " (" + h.name() + ")";
      return switch (h.what()) {
         case Drives.STAR -> "a falling star" + name + " came down";
         case Drives.RAID -> "bandits" + (h.name().isEmpty() ? "" : " led by " + h.name()) + " marched on the village";
         case Drives.MIGRATION -> h.said().replace(" passed by.", "").toLowerCase(Locale.ROOT) + name + " passed by";
         case Drives.HARVEST -> "the crops came up wonderfully fast" + name;
         case Drives.STORM -> "a storm" + name + " broke";
         case Drives.CARAVAN -> "a caravan came by on the road";
         default -> null;
      };
   }

   /** Its parameters, as the model is told them: each with its bounds. */
   static Map<String, String> bounds(String event) {
      Map<String, String> out = new LinkedHashMap<>();
      BOUNDS.getOrDefault(event, Map.of()).forEach((k, b) -> out.put(k, b[0] + " to " + b[1]));
      return out;
   }
}

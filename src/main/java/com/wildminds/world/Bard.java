package com.wildminds.world;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wildminds.Config;
import com.wildminds.WildMinds;
import com.wildminds.ai.LocalModel;
import com.wildminds.worldengine.Drives;
import com.wildminds.worldengine.Trait;
import com.wildminds.worldengine.WorldMind;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/**
 * The world's voice: the local language model (the {@code ai} settings: Ollama, or an OpenAI-style server), asked to tell
 * each event the Storyteller has drawn: to give it its shape (within the same bounds as the Storyteller's), its kind
 * (from what the land has), a name, and its lines. It is asked ahead, as an event builds (the World Engine foresees what
 * it is about to do), so its telling is usually there by the time the event begins; asked for an event begun at once,
 * its lines for the later moments may still come in time. Whatever it answers is checked: a name or line that is too
 * long, or loses a {placeholder}, or a kind the land has not, is left as the Storyteller drew it, and every parameter is
 * kept within its bounds. Without the model (not running, not ready, or {@code world.ai} off) the Storyteller's telling
 * stands alone.
 */
public final class Bard {
   static final String SYSTEM = "You are the voice of the world in a Minecraft fantasy realm. You retell the world's events as an old storyteller "
      + "would: short, vivid, plain English, no quotation marks, no markdown, no emoji. You always answer with one JSON object, in exactly the "
      + "form you are given, filled in, and nothing else.";
   static final Pattern PLACEHOLDER = Pattern.compile("\\{[a-z]+}");
   /** What each event is, for the model. */
   static final Map<String, String> WHAT = Map.of(
      Drives.STORM, "a storm breaks over the land",
      Drives.RAID, "bandits march from their camp on a settlement; the name is their chief's, if a chief leads them",
      Drives.MIGRATION, "a herd of wild animals passes by a traveller out in the wild; the name is the herd's",
      Drives.STAR, "a falling star streaks down out of the night and lands in the wild, leaving a crater with star-iron at its heart; the name is the star's",
      Drives.HARVEST, "a settlement's crops come up wonderfully fast, a boon for those who have had a hard time",
      Drives.CARAVAN, "a caravan of pack donkeys sets out along a road between settlements; the kind is its goods (one or two words)");
   /** What each parameter means, for the model. */
   static final Map<String, String> MEANS = Map.ofEntries(
      Map.entry("storm.minutes", "how long it rains"), Map.entry("storm.thunder", "1: a thunderstorm, 0: rain only"),
      Map.entry("storm.strokes", "distant strokes of lightning as it opens"), Map.entry("raid.band", "how many bandits march"),
      Map.entry("raid.chief", "1: a named chief leads them"), Map.entry("migration.size", "how many animals"),
      Map.entry("migration.young", "the share of young among them"), Map.entry("migration.side", "how many blocks off it passes the traveller"),
      Map.entry("star.size", "how big it is (its crater)"), Map.entry("star.trail", "its trail: 0 white, 1 sparkling, 2 blue soul-fire, 3 flame"),
      Map.entry("star.richness", "how rich what lies at its heart"), Map.entry("harvest.strength", "how many stages the crops grow at a time"),
      Map.entry("harvest.reach", "how far from the bell the fields are blessed (blocks)"));
   /** What each moment's line is said for. */
   static final Map<String, String> MOMENT = Map.of("begin", "said to those near as it begins", "cry", "shouted by a villager", "won",
      "said when the bandits are all dead", "fled", "said when the bandits fall back", "gone", "said when the herd has passed on", "landed",
      "said as it lands ({dir} is where it fell)", "end", "said when the crops are grown");

   /** What the model may not change of an event's shape: what kind of event it is (a thunderstorm or not; led by a chief or not). */
   static final java.util.Set<String> FIXED = java.util.Set.of("storm.thunder", "raid.chief");

   /** How long the model is given to tell one (seconds): no one waits on it, and a small machine may be slow. */
   static final int PATIENCE = 180;
   /** Whether it is telling one now (it is asked one at a time). */
   private static volatile boolean busy;

   private Bard() {
   }

   /** Whether the model is to be asked now. */
   public static boolean on() {
      return Config.get.world.ai && LocalModel.usable();
   }

   /** {@code t} told again by the model, if it is to be asked (once; and one at a time): applied when it answers. */
   static void imagine(WorldMind mind, Telling t) {
      if (t.asked || busy || !on()) {
         return;
      }

      t.asked = true;
      busy = true;
      List<LocalModel.Line> lines = List.of(new LocalModel.Line("system", SYSTEM), new LocalModel.Line("user", prompt(mind, t)));
      MinecraftServer server = mind.level().getServer();
      LocalModel.chat(lines, 360, true, Math.max(PATIENCE, Config.get.ai.timeoutSeconds)).whenComplete((raw, err) -> busy = false).thenAccept(raw -> server.execute(() -> {
         if (raw != null && !apply(t, raw)) {
            WildMinds.LOGGER.debug("Wild Minds world: the model's telling of {} was not used: {}", t.event, raw);
         }
      }));
   }

   /**
    * What the model is told: the event, where and when, the world's temper, what has happened lately, each part of the
    * draft with what it may be, and the answer to fill in (a small model keeps to a form it is shown far better than to
    * one it is told of).
    */
   static String prompt(WorldMind mind, Telling t) {
      ServerLevel level = mind.level();
      long day = level.getOverworldClockTime() % 24000L;
      StringBuilder s = new StringBuilder("The world brings about an event. Tell it again, in your own words, changing the draft as you like.\n");
      s.append("Event: ").append(t.event).append(": ").append(WHAT.getOrDefault(t.event, t.event)).append(".\n");
      s.append("Where: ").append(t.place).append(". Time: ").append(day < 6000L ? "morning" : day < 12000L ? "afternoon" : day < 13000L ? "evening" : "night")
         .append(". Weather: ").append(level.isThundering() ? "thunder" : level.isRaining() ? "rain" : "fair").append(". The world: ").append(temper(mind))
         .append(".\n");
      List<String> lately = new ArrayList<>();
      for (WorldMind.Happening h : mind.history()) {
         String said = Storyteller.summary(h);
         if (said != null && lately.size() < 3) {
            lately.add(said);
         }
      }

      s.append("Lately in the world: ").append(lately.isEmpty() ? "nothing much" : String.join("; ", lately)).append(".\n");
      if (Drives.STORM.equals(t.event)) {
         s.append(t.flag("thunder") ? "It is a thunderstorm.\n" : "It is rain only: no thunder, no lightning.\n");
      }

      boolean named = named(t);
      if (Drives.RAID.equals(t.event)) {
         s.append(named ? "A chief leads them: the name is the chief's.\n" : "No chief leads them, and they have no name.\n");
      }

      JsonObject form = new JsonObject();
      if (named) {
         form.addProperty("name", t.name);
      }
      List<String> kinds = kinds(t);
      boolean kinded = !kinds.isEmpty() || Drives.CARAVAN.equals(t.event);
      if (kinded) {
         form.addProperty("kind", t.kind);
      }

      Map<String, double[]> bounds = Storyteller.BOUNDS.getOrDefault(t.event, Map.of());
      if (!bounds.isEmpty()) {
         s.append("Its shape, numbers each within its range:\n");
         JsonObject params = new JsonObject();
         bounds.forEach((k, b) -> {
            if (FIXED.contains(t.event + "." + k)) {
               return;
            }

            double v = Math.round(t.num(k) * 100.0) / 100.0;
            s.append("- ").append(k).append(": from ").append(number(b[0])).append(" to ").append(number(b[1])).append(" (")
               .append(MEANS.getOrDefault(t.event + "." + k, k)).append(")\n");
            params.addProperty(k, v);
         });
         form.add("params", params);
      }

      if (!kinds.isEmpty()) {
         s.append("Its kind: one of ").append(String.join(", ", kinds)).append(".\n");
      } else if (kinded) {
         s.append("Its kind: its goods, one or two words.\n");
      }

      if (named) {
         s.append("Its name: a few words.\n");
      }

      s.append("Its lines, one sentence each, at most 25 words:\n");
      JsonObject lines = new JsonObject();
      for (String m : Storyteller.MOMENTS.getOrDefault(t.event, List.of())) {
         String draft = t.lines.getOrDefault(m, "");
         List<String> keep = new ArrayList<>();
         Matcher ph = PLACEHOLDER.matcher(draft);
         while (ph.find()) {
            if (!keep.contains(ph.group()) && (named || !ph.group().equals("{name}"))) {
               keep.add(ph.group() + " (" + HOLDS.getOrDefault(ph.group(), "filled in by the game") + ")");
            }
         }

         s.append("- ").append(m).append(": ").append(MOMENT.getOrDefault(m, m)).append(keep.isEmpty() ? "" : "; keep " + String.join(" and ", keep)
            + " in it, braces and all").append("\n");
         lines.addProperty(m, draft);
      }

      form.add("lines", lines);
      s.append("The game fills in each {word} in braces. Never write a direction (north, east...) yourself.\n");
      s.append("Here is the draft. Answer with it rewritten: the same keys, your own name and lines, and nothing else:\n").append(form);
      return s.toString();
   }

   /** What each placeholder holds, for the model. */
   static final Map<String, String> HOLDS = Map.of("{dir}", "which way it is", "{from}", "which way the camp lies", "{to}", "where it goes",
      "{place}", "the settlement", "{name}", "its name", "{kind}", "its goods");

   /** Whether {@code t} has a name the model is to give (a raid led by no chief has none). */
   static boolean named(Telling t) {
      return !t.name.isEmpty() && !(Drives.RAID.equals(t.event) && !t.flag("chief"));
   }

   /** The world's temper in words, for the model ("a wrathful, whimsical world"). */
   static String temper(WorldMind mind) {
      List<String> words = new ArrayList<>();
      String[][] sides = {{"WRATH", "wrathful", "gentle"}, {"MERCY", "merciful", "unforgiving"}, {"RESTLESSNESS", "restless", "slow"},
         {"WHIMSY", "whimsical", "plain"}, {"ORDER", "orderly", "lawless"}, {"CAPRICE", "capricious", "steady"}};
      for (String[] s : sides) {
         float v = mind.trait(Trait.valueOf(s[0]));
         if (v > 0.66F) {
            words.add(s[1]);
         } else if (v < 0.33F) {
            words.add(s[2]);
         }
      }

      return words.isEmpty() ? "an even-tempered world" : "a " + String.join(", ", words) + " world";
   }

   /** What kinds {@code t} may be told as (entity ids of the herds its land has); none for an event of free kind or none. */
   static List<String> kinds(Telling t) {
      if (!Drives.MIGRATION.equals(t.event)) {
         return List.of();
      }

      return Storyteller.HERDS.getOrDefault(t.land, List.of(t.kind));
   }

   /** The model's answer {@code raw}, checked and laid over {@code t}; whether any of it was used. */
   public static boolean apply(Telling t, String raw) {
      JsonObject o = parse(raw);
      if (o == null) {
         return false;
      }

      boolean used = false;
      boolean named = named(t);
      String drafted = t.name;
      // (an event already under way keeps its name and shape: only its words for what is still to come are taken)
      String name = t.begun || !named ? null : unprompt(text(o, "name", 48));
      if (name != null && name.matches("[\\p{L} '\\-]{2,48}") && !name.toLowerCase(Locale.ROOT).matches(".*\\b(draft|none|name)\\b.*")) {
         t.name = Character.isUpperCase(drafted.isEmpty() ? 'A' : drafted.charAt(0)) || !name.startsWith("The ") ? name : "t" + name.substring(1);
         used = true;
      }

      boolean wrongKind = false;

      String kind = t.begun ? null : text(o, "kind", 24);
      if (kind != null && !kind.isEmpty()) {
         List<String> kinds = kinds(t);
         String id = kind.contains(":") ? kind.toLowerCase(Locale.ROOT) : "minecraft:" + kind.toLowerCase(Locale.ROOT).replace(' ', '_');
         if (Drives.MIGRATION.equals(t.event)) {
            if (kinds.contains(id)) {
               t.kind = id;
               used = true;
            } else {
               // (an animal the land has not: what it says was said of that animal, and is left too)
               wrongKind = true;
            }
         } else if (Drives.CARAVAN.equals(t.event) && kind.matches("[\\p{L} ]{2,24}")) {
            t.kind = kind.toLowerCase(Locale.ROOT);
            used = true;
         }
      }

      if (!t.begun && o.has("params") && o.get("params").isJsonObject()) {
         for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("params").entrySet()) {
            Double v = number(e.getValue());
            Double c = v == null || FIXED.contains(t.event + "." + e.getKey()) ? null : Storyteller.clamp(t.event, e.getKey(), v);
            if (c != null) {
               t.params.put(e.getKey(), c);
               used = true;
            }
         }
      }

      if (!wrongKind && o.has("lines") && o.get("lines").isJsonObject()) {
         JsonObject lines = o.getAsJsonObject("lines");
         for (String moment : Storyteller.MOMENTS.getOrDefault(t.event, List.of())) {
            String draft = t.lines.get(moment);
            String line = draft == null ? null : repair(draft, unprompt(text(lines, moment, 200)));
            if (line != null && named) {
               // (its name, the drawn one or its own, said outright: the name it has now, always)
               for (String n : new String[] {drafted, t.name}) {
                  if (n.length() >= 3) {
                     line = Pattern.compile(Pattern.quote(n), Pattern.CASE_INSENSITIVE).matcher(line).replaceAll("{name}");
                  }
               }
            }

            if (line != null && line.length() >= 3 && draft != null && keeps(draft, line) && (named || !line.contains("{name}") || draft.contains("{name}"))) {
               t.lines.put(moment, line);
               used = true;
            }
         }
      }

      t.imagined = used;
      return used;
   }

   static final Pattern PROMPTED = Pattern.compile("^(?:(?:the )?draft(?: has)?|now|line|name)\\s*[:\\-]?\\s*", Pattern.CASE_INSENSITIVE);
   static final Pattern COMPASS = Pattern.compile("\\b(?:north|south)(?:[- ]?(?:east|west))?\\b|\\b(?:east|west)\\b", Pattern.CASE_INSENSITIVE);

   /** {@code s} without words of the prompt a small model may copy ("the draft has ..."); null for null. */
   static @Nullable String unprompt(@Nullable String s) {
      if (s == null) {
         return null;
      }

      String was;
      do {
         was = s;
         s = PROMPTED.matcher(s).replaceFirst("").trim();
      } while (!s.equals(was));

      return s;
   }

   /**
    * {@code line} with a direction it wrote outright where {@code draft} has {dir} or {from} (which a small model fills in,
    * and cannot know) put back as the placeholder; null for null.
    */
   static @Nullable String repair(String draft, @Nullable String line) {
      if (line == null) {
         return null;
      }

      for (String p : new String[] {"{dir}", "{from}"}) {
         if (draft.contains(p) && !line.contains(p)) {
            Matcher m = COMPASS.matcher(line);
            if (m.find()) {
               line = line.substring(0, m.start()) + p + line.substring(m.end());
            }
         }
      }

      return line;
   }

   /** Whether {@code line} keeps every {placeholder} {@code draft} has (but {name}, which a line may say outright), and adds none. */
   static boolean keeps(String draft, String line) {
      Matcher m = PLACEHOLDER.matcher(draft);
      while (m.find()) {
         if (!m.group().equals("{name}") && !m.group().equals("{place}") && !line.contains(m.group())) {
            return false;
         }
      }

      Matcher n = PLACEHOLDER.matcher(line);
      while (n.find()) {
         if (!draft.contains(n.group()) && !n.group().equals("{name}") && !n.group().equals("{place}")) {
            return false;
         }
      }

      return true;
   }

   /** The JSON object in {@code raw} (a model may think aloud first, or wrap it), or null. */
   static @Nullable JsonObject parse(String raw) {
      String s = raw.replaceAll("(?s)<think>.*?</think>", "");
      int a = s.indexOf('{');
      int b = s.lastIndexOf('}');
      if (a < 0 || b <= a) {
         return null;
      }

      try {
         JsonElement e = JsonParser.parseString(s.substring(a, b + 1));
         return e.isJsonObject() ? e.getAsJsonObject() : null;
      } catch (RuntimeException e) {
         return null;
      }
   }

   /** {@code key} of {@code o} as one plain line of at most {@code max}: no quotes about it, no colour codes; null if none, or too long. */
   static @Nullable String text(JsonObject o, String key, int max) {
      if (!o.has(key) || !o.get(key).isJsonPrimitive()) {
         return null;
      }

      String s = o.get(key).getAsString().replaceAll("[\\r\\n\\t]+", " ").replace("§", "").replaceAll("\\p{Cntrl}", "").trim();
      while (s.length() >= 2 && "\"'“”".indexOf(s.charAt(0)) >= 0 && "\"'“”".indexOf(s.charAt(s.length() - 1)) >= 0) {
         s = s.substring(1, s.length() - 1).trim();
      }

      s = s.replaceAll("[,;\\s]+$", "");
      return s.length() > max ? null : s;
   }

   /** {@code v} as the model is told it: "4", "0.4". */
   static String number(double v) {
      return v == Math.rint(v) ? Long.toString((long)v) : Double.toString(v);
   }

   static @Nullable Double number(JsonElement e) {
      try {
         if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
            return e.getAsBoolean() ? 1.0 : 0.0;
         }

         return e.isJsonPrimitive() ? e.getAsDouble() : null;
      } catch (RuntimeException ex) {
         return null;
      }
   }
}

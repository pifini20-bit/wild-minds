package com.wildminds.villager;

import com.wildminds.liveengine.Seeds;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import org.jspecify.annotations.Nullable;

/**
 * A villager's own words for whatever else a player says, with no language model about: sums worked out; a player's
 * name and likes remembered and brought up again; favourites of its own (the same each time it is asked: drawn from
 * its id); opinions of anything asked about (likewise its own, steady); what it knows of the world (diamonds, creepers,
 * the Nether, the End...), as a villager knows it; questions answered as questions are (yes or no, maybe; can you...?
 * where is...? why...?); what the player says of themselves turned back to them, as people do; and the rest taken up by
 * its weightiest word ("Rain? Tell me more.").
 */
final class Ramble {
   private static final Map<UUID, Map<String, String>> ABOUT_PLAYERS = new HashMap<>();
   private static final Set<String> STOP = Set.of("the", "a", "an", "and", "or", "but", "is", "are", "was", "were", "be", "to", "of", "in", "on", "at", "for",
      "with", "it", "its", "this", "that", "these", "those", "you", "your", "i", "me", "my", "we", "our", "they", "them", "he", "she", "him", "her", "do",
      "does", "did", "have", "has", "had", "what", "who", "where", "when", "why", "how", "can", "could", "would", "should", "will", "just", "so", "very",
      "really", "about", "think", "know", "like", "not", "dont", "im", "youre", "there", "here", "some", "any", "all", "get", "got", "go", "too", "also",
      "then", "than", "if", "as", "by", "from", "up", "out", "into", "over", "much", "many", "more", "most", "yes", "no", "ok", "okay", "well", "want",
      "need", "make", "see", "say", "tell", "let", "one", "thing", "things");
   static final Map<String, String[]> FAVOURITES = Map.of(
      "colour", new String[]{"green", "blue", "gold", "red", "purple", "white", "orange", "brown"},
      "food", new String[]{"bread", "pumpkin pie", "baked potatoes", "carrots", "cookies", "beetroot soup", "apples", "cake"},
      "animal", new String[]{"cats", "sheep", "cows", "chickens", "horses", "llamas", "rabbits", "parrots"},
      "block", new String[]{"emerald blocks", "hay bales", "oak planks", "cobblestone", "flowers", "bookshelves", "glass", "lanterns"},
      "season", new String[]{"spring", "summer", "autumn", "winter"},
      "time", new String[]{"morning", "noon", "evening", "the quiet of night"},
      "place", new String[]{"the village well", "my own bed", "the fields at dusk", "the bell square", "the riverbank"},
      "flower", new String[]{"poppies", "dandelions", "cornflowers", "tulips", "lilies of the valley", "sunflowers"},
      "mob", new String[]{"iron golems", "cats", "bees", "axolotls", "allays"},
      "item", new String[]{"emeralds", "a good hoe", "my hat", "maps", "books", "a warm loaf"});
   private static final Map<String, String> KNOWS = new HashMap<>();

   static {
      KNOWS.put("diamond", "Diamonds? Deep underground, they say. I've only ever seen one, at the toolsmith's.");
      KNOWS.put("diamonds", KNOWS.get("diamond"));
      KNOWS.put("emerald", "Emeralds are what we trade in. Can't get enough of them!");
      KNOWS.put("emeralds", KNOWS.get("emerald"));
      KNOWS.put("creeper", "Creepers! Green, silent, and they explode. Keep away from them.");
      KNOWS.put("creepers", KNOWS.get("creeper"));
      KNOWS.put("zombie", "Zombies come out at night. Lock your door, that's what I do.");
      KNOWS.put("zombies", KNOWS.get("zombie"));
      KNOWS.put("skeleton", "Skeletons shoot arrows. Nasty things.");
      KNOWS.put("nether", "The Nether? A place of fire, so I've heard. Why would anyone go there?");
      KNOWS.put("end", "The End? Sounds like a story to frighten children.");
      KNOWS.put("dragon", "A dragon?! You're pulling my leg.");
      KNOWS.put("ender", "Endermen... don't look them in the eye. Everyone knows that.");
      KNOWS.put("enderman", KNOWS.get("ender"));
      KNOWS.put("redstone", "Redstone is a mystery to me. The cleric knows more.");
      KNOWS.put("enchanting", "Enchanting? Ask the librarian, they've got the books.");
      KNOWS.put("pillager", "Pillagers! They raid villages like ours. I hate them.");
      KNOWS.put("pillagers", KNOWS.get("pillager"));
      KNOWS.put("golem", "Our golem keeps us safe. Big, quiet, dependable.");
      KNOWS.put("witch", "Witches live in swamp huts and throw potions. Stay clear!");
      KNOWS.put("ocean", "The ocean? I've never seen it. Is it very big?");
      KNOWS.put("minecraft", "Mine... craft? Is that a kind of trade?");
      KNOWS.put("steve", "Steve? There are a lot of travellers called that, it seems.");
      KNOWS.put("herobrine", "Shh! Don't say that name.");
      KNOWS.put("sheep", "Sheep give us wool. The shepherd loves them.");
      KNOWS.put("wolf", "Wolves are fine if you leave them be. Sheep don't agree.");
      KNOWS.put("cat", "Cats keep the creepers away. I'm very fond of them.");
      KNOWS.put("bee", "Bees make honey. Don't poke the nest!");
      KNOWS.put("phantom", "Phantoms come for people who don't sleep. So go to bed!");
   }

   private Ramble() {
   }

   /**
    * Its answer to what it understands exactly (a sum, a name, a liking, a favourite, an opinion asked), before anything
    * else is made of what was said; null if it is none of those.
    */
   static @Nullable String precise(Villager v, String player, UUID playerId, String text, String norm, RandomSource r) {
      Map<String, String> about = ABOUT_PLAYERS.computeIfAbsent(playerId, k -> new HashMap<>());
      String t = norm.trim();
      String called = about.getOrDefault("name", player);
      String sum = sum(text);
      if (sum != null) {
         return pick(r, "That's " + sum + ". I'm good with numbers, from counting emeralds.", sum + ", if I counted right.", "Easy! " + sum + ".");
      }

      Matcher m;
      if ((m = Pattern.compile("^(?:my name is|call me|i am called|im called) ([a-z0-9]+)").matcher(t)).find()) {
         String n = cap(m.group(1));
         about.put("name", n);
         return pick(r, "Nice to meet you, " + n + "!", n + "? I'll remember that.", "Hello, " + n + "! I'm " + Names.of(v) + ".");
      }

      if (t.matches(".*\\b(whats|what is) my name\\b.*") || t.matches(".*\\bdo you (know|remember) (me|my name)\\b.*")) {
         return about.containsKey("name") ? "You're " + about.get("name") + ", of course!" : "You're " + player + ", aren't you?";
      }

      if ((m = Pattern.compile("^i (?:really )?(?:like|love|enjoy) (.+)$").matcher(t)).find()) {
         String thing = m.group(1);
         about.put("likes", thing);
         return pick(r, "You like " + thing + "? " + opinion(v, thing, r), "Oh, " + thing + "! Good taste.", "I'll remember you like " + thing + ".");
      }

      if (t.matches(".*\\bwhat do i like\\b.*")) {
         return about.containsKey("likes") ? "You like " + about.get("likes") + ", you told me!" : "You haven't told me yet!";
      }

      if ((m = Pattern.compile("\\b(?:whats|what is) your fav(?:ou?rite)? (\\w+)").matcher(t)).find()
         || (m = Pattern.compile("\\bfav(?:ou?rite)? (\\w+)").matcher(t)).find()) {
         String kind = m.group(1).replace("color", "colour");
         String[] options = FAVOURITES.get(kind);
         if (options == null && kind.endsWith("s")) {
            options = FAVOURITES.get(kind.substring(0, kind.length() - 1));
         }

         if (options != null) {
            String fav = options[Seeds.mix(v.getUUID(), kind.hashCode()) % options.length];
            return pick(r, "My favourite " + kind + "? " + cap(fav) + ", without a doubt.", "I'd say " + fav + ".", cap(fav) + "! Don't tell anyone.");
         }

         return "My favourite " + kind + "? Hmm, I've never thought about it.";
      }

      if ((m = Pattern.compile("^do you (?:like|love|enjoy) (.+)$").matcher(t)).find()) {
         return opinion(v, m.group(1), r);
      }

      return null;
   }

   /** Its answer to the rest (what it knows of, questions, what they say of themselves, a word taken up); null if nothing. */
   static @Nullable String loose(Villager v, String player, UUID playerId, String norm, RandomSource r) {
      String t = norm.trim();
      Matcher m;
      String called = ABOUT_PLAYERS.computeIfAbsent(playerId, k -> new HashMap<>()).getOrDefault("name", player);
      for (String w : t.split(" ")) {
         String known = KNOWS.get(w);
         if (known != null) {
            return known;
         }
      }

      if ((m = Pattern.compile("^can you (.+)$").matcher(t)).find() || (m = Pattern.compile("^will you (.+)$").matcher(t)).find()) {
         String what = reflect(m.group(1));
         return pick(r, cap(what) + "? Me? I'm just a villager.", "I don't think I can " + what + ".", "Hmm, " + what + "... maybe one day.");
      }

      if ((m = Pattern.compile("^(?:where is|wheres|where are) (.+)$").matcher(t)).find()) {
         return pick(r, cap(m.group(1)) + "? Somewhere out there, I suppose. I rarely leave the village.", "No idea where " + m.group(1)
            + " is. Ask the cartographer!");
      }

      if ((m = Pattern.compile("^(?:what is|whats|what are|who is|whos) (.+)$").matcher(t)).find()) {
         String what = m.group(1);
         return pick(r, cap(what) + "? Never heard of it. Is it something you eat?", "Hmm, " + what + "... the librarian might know.",
            "I'm not sure what " + what + " is. You travellers know so many strange things.");
      }

      if (t.startsWith("why ")) {
         return pick(r, "Why? Hmm, that's a big question.", "I wonder that too, sometimes.", "Because that's how things are, I suppose.");
      }

      if ((m = Pattern.compile("^i(?:m| am) (?:so |very |really )?(\\w+)").matcher(t)).find()) {
         String how = m.group(1);
         return pick(r, "Why are you " + how + "?", "You're " + how + "? Tell me about it.", "Being " + how + " isn't so bad, is it?");
      }

      if ((m = Pattern.compile("^(?:you are|youre) (?:so |very |really )?(.+)$").matcher(t)).find()) {
         return pick(r, "Me, " + m.group(1) + "? You think so?", "Ha! Maybe I am.", "Nobody's told me that before.");
      }

      if (t.matches("^(do|does|did|is|are|was|were|can|could|will|would|should|have|has|am) .*")) {
         // a yes-or-no question: its own answer (the same each time it is asked)
         int seed = Seeds.mix(v.getUUID(), t.hashCode()) % 6;
         return new String[]{"Yes, I think so!", "Hmm, I doubt it.", "Maybe? Hard to say.", "Of course!", "No, not at all.", "I'd have to ask the others."}[seed];
      }

      String word = weightiest(t);
      if (word != null) {
         return pick(r, cap(word) + "? Tell me more.", "Hm, " + word + "... I'll have to think about that.", "Interesting! I don't know much about " + word + ".",
            "You talk a lot about " + word + ", " + called + ".", "Ah, " + word + ". Yes, yes.");
      }

      return null;
   }

   /** Its own opinion of {@code thing} (steady: the same each time). */
   static String opinion(Villager v, String thing, RandomSource r) {
      for (String[] favs : FAVOURITES.values()) {
         for (String f : favs) {
            if (thing.contains(f) || f.contains(thing)) {
               return "I love " + thing + "!";
            }
         }
      }

      return switch (Seeds.mix(v.getUUID(), thing.hashCode()) % 4) {
         case 0 -> "I love " + thing + "!";
         case 1 -> cap(thing) + "? It's alright.";
         case 2 -> "Not really my thing, " + thing + ".";
         default -> "I've never tried " + thing + ", to be honest.";
      };
   }

   /** A sum in it (7 + 5, 6 times 7, 10 minus 3, 8 divided by 2), worked out; null if none. */
   static @Nullable String sum(String text) {
      Matcher m = Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*(\\+|-|\\*|x|/|plus|minus|times|divided by)\\s*(-?\\d+(?:\\.\\d+)?)").matcher(text.toLowerCase(Locale.ROOT));
      if (!m.find()) {
         return null;
      }

      double a = Double.parseDouble(m.group(1));
      double b = Double.parseDouble(m.group(3));
      double out = switch (m.group(2)) {
         case "+", "plus" -> a + b;
         case "-", "minus" -> a - b;
         case "*", "x", "times" -> a * b;
         default -> b == 0.0 ? Double.NaN : a / b;
      };
      if (Double.isNaN(out)) {
         return "nothing, you can't divide by zero";
      }

      return out == Math.rint(out) ? String.valueOf((long)out) : String.format(Locale.ROOT, "%.2f", out);
   }

   /** The weightiest word said (the longest that is not a little word). */
   static @Nullable String weightiest(String norm) {
      String best = null;
      for (String w : norm.split(" ")) {
         if (w.length() > 3 && !STOP.contains(w) && (best == null || w.length() > best.length())) {
            best = w;
         }
      }

      return best;
   }

   /** What they said of themselves, turned round (my -> your, I -> you...). */
   static String reflect(String s) {
      StringBuilder out = new StringBuilder();
      for (String w : s.split(" ")) {
         out.append(out.isEmpty() ? "" : " ").append(switch (w) {
            case "my" -> "your";
            case "me" -> "you";
            case "i" -> "you";
            case "your" -> "my";
            case "you" -> "me";
            case "am" -> "are";
            default -> w;
         });
      }

      return out.toString();
   }

   static String cap(String s) {
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }
}

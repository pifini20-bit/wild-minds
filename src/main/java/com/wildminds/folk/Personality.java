package com.wildminds.folk;

import com.wildminds.fauna.Seeds;
import com.wildminds.villager.Lines;
import java.util.Locale;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * Each of the Wild Folk has a personality, the same for it always (drawn from its id, so its client knows it too): it
 * colours what it says (its own lines for greetings, idle musings, thanks, waking and bedtime, said more often than the
 * common ones), what the language model is told of it, and how it spends an idle hour (Pastime): the energetic jog, the
 * tough exercise, the dreamy read and gaze, the elegant sit about in style, the night owl comes alive after dark.
 */
public enum Personality {
   SUNNY("sunny", "Sunny", "warm, kind and cheerful; you see the best in everyone and say so"),
   ELEGANT("elegant", "Elegant", "refined and a little vain; you love fine things, fine words and being admired, and you laugh like a duchess"),
   NIGHT_OWL("night_owl", "Night Owl", "calm, dry and unhurried; you come alive after dark, love the stars and the quiet, and find mornings a trial"),
   TOUGH("tough", "Tough", "blunt, brave and gruff; you respect strength and hard work, waste no words, and fear nothing (or say so)"),
   ENERGETIC("energetic", "Energetic", "bursting with energy; you talk fast, get excited about everything, and can never sit still"),
   DREAMY("dreamy", "Dreamy", "a daydreamer, gentle and a little scatterbrained; you wonder aloud about odd things and lose track of what you were doing");

   public final String id;
   public final String label;
   final String nature;

   Personality(String id, String label, String nature) {
      this.id = id;
      this.label = label;
      this.nature = nature;
   }

   /** {@code v}'s personality (one of the Wild Folk's; any villager's, if asked). */
   public static Personality of(Villager v) {
      return values()[Seeds.mix(v.getUUID(), 0x70657273L) % values().length];
   }

   /** The key of a line to say: this personality's own for {@code key}, if it has one, more often than not. */
   public static String key(Villager v, String key) {
      if (!(v instanceof WildFolk)) {
         return key;
      }

      String own = key + "." + of(v).id;
      return Lines.has(own) && v.getRandom().nextFloat() < 0.65F ? own : key;
   }

   /** What the language model is told of it. */
   public static String persona(Villager v) {
      if (!(v instanceof WildFolk)) {
         return "";
      }

      Personality p = of(v);
      return "Your personality: " + p.label.toLowerCase(Locale.ROOT) + ". You are " + p.nature + ".\n";
   }

   static {
      // greetings
      Lines.put("greet.friend.sunny", "{player}! You just made my whole day!", "Hello, hello, {player}! Isn't it lovely out?",
         "Oh, {player}, I was hoping I'd see you!");
      Lines.put("greet.friend.elegant", "Ah, {player}. Charmed, as always.", "{player}! You do have impeccable timing, darling.",
         "Why, {player}, you're looking almost as good as me.");
      Lines.put("greet.friend.night_owl", "Evening, {player}. ...Is it evening? It should be.", "Oh. {player}. Hey.",
         "{player}. Seen the stars lately?");
      Lines.put("greet.friend.tough", "{player}. Good.", "Still standing, {player}? Good on you.", "Hey. {player}. Been training?");
      Lines.put("greet.friend.energetic", "{player}!! Hi hi hi! Guess what I did today!", "Oh wow, {player}! Race you to the bell!",
         "{player}! Finally! I've got SO much to tell you!");
      Lines.put("greet.friend.dreamy", "Oh... {player}. I was just thinking about clouds.", "Hello, {player}. Did you ever notice how bees hum in tune?",
         "{player}! Or... wait, yes, it's you. Hello!");
      Lines.put("greet.stranger.sunny", "Hello there! Welcome, welcome!", "A new friend! How wonderful!");
      Lines.put("greet.stranger.elegant", "And who might you be?", "A visitor. How... rustic.");
      Lines.put("greet.stranger.night_owl", "Hm. New face.", "Don't mind me. Just waiting for the moon.");
      Lines.put("greet.stranger.tough", "Who're you?", "State your business.");
      Lines.put("greet.stranger.energetic", "Ooh, a stranger! Hi! Where're you from? What's that? Can I see?", "Hi!! I'm {name}!");
      Lines.put("greet.stranger.dreamy", "Oh, hello... have we met in a dream?", "Hello, wanderer.");
      // idle musings
      Lines.put("muse.sunny", "What a beautiful day!", "La la la, life is good!", "I should bake something for the neighbours.");
      Lines.put("muse.elegant", "Ho ho ho! Simply divine.", "One must always look one's best.", "This hat? It's nothing. Imported.");
      Lines.put("muse.night_owl", "*yawn* Too bright out.", "Can't wait for nightfall.", "The moon's my kind of company.");
      Lines.put("muse.tough", "Hmph.", "Twenty more push-ups.", "No creeper scares me.");
      Lines.put("muse.energetic", "Gotta go fast!", "I can't sit still!", "What next, what next?!");
      Lines.put("muse.dreamy", "Do fish ever get thirsty?", "What if the sky is the sea, upside down?", "Where was I going again...?");
      // thanks
      Lines.put("thanks.sunny", "Thank you so, so much!", "You're the best, {player}!");
      Lines.put("thanks.elegant", "A pleasure, darling.", "Splendid. Do come again.");
      Lines.put("thanks.night_owl", "Thanks. Come back after dark, it's quieter.", "'Preciate it.");
      Lines.put("thanks.tough", "Fair deal.", "Good trade. No haggling. I like that.");
      Lines.put("thanks.energetic", "Woohoo! Thanks thanks thanks!", "Yes! Deal! Again?");
      Lines.put("thanks.dreamy", "Oh! Thank you... I think?", "Lovely... like a shooting star.");
      // the day
      Lines.put("wake.night_owl", "Ugh. Morning.", "Five more hours...", "Who invented sunrise?");
      Lines.put("wake.energetic", "MORNING! Let's go!", "Up up up!");
      Lines.put("bedtime.night_owl", "Bed? The night's only starting.", "Fine, fine. I'll lie down. Won't sleep.");
      Lines.put("bedtime.sunny", "Sweet dreams, everyone!", "What a lovely day it was.");
      Lines.put("bedtime.elegant", "Beauty sleep. Essential.", "Goodnight, my adoring public.");
   }
}

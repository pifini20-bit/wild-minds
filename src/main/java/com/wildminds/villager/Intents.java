package com.wildminds.villager;

import java.util.Locale;
import java.util.Set;

/**
 * What a player means by what they say to a villager: the words looked for (whole words, or phrases), the first kind
 * that matches in this order winning (so "how are you" is asked, not greeted). A greeting is noted besides.
 */
enum Intents {
   BYE("bye", "goodbye", "see you", "see ya", "farewell", "later", "cya", "good night", "goodnight", "gotta go"),
   INSULT("stupid", "idiot", "dumb", "ugly", "hate you", "shut up", "loser", "smelly", "stinky", "fool", "moron", "go away", "annoying", "useless"),
   GIFT("for you", "have this", "a gift", "a present", "take this", "here you go", "gift", "present"),
   MARRY("marry me", "marry", "date me", "kiss"),
   NAME("your name", "who are you", "what are you called", "whats your name", "introduce yourself", "who r u"),
   HOW("how are you", "how are u", "hows it going", "how is it going", "how do you feel", "how you doing", "are you ok", "you ok", "how have you been",
      "hows life", "how is life", "whats up", "how r u", "you alright", "are you alright"),
   OPINION_ME("do you like me", "what do you think of me", "do you trust me", "are we friends", "remember me", "do you know me", "am i your friend"),
   FOLLOW("follow me", "come with me", "come here", "come along", "follow"),
   STAY("stay here", "wait here", "stop following", "stay", "wait"),
   HOME("where do you live", "your home", "your house", "your bed", "where do you sleep", "where is your home", "where's your house"),
   BELL("bell", "meeting point", "town square", "village center", "village centre"),
   WORKPLACE("workstation", "where do you work", "job site", "workplace", "work station"),
   TRADE("trade", "buy", "sell", "wares", "emerald", "emeralds", "price", "prices", "deal", "shop", "what do you have"),
   JOB("your job", "what do you do", "profession", "occupation", "work", "what are you"),
   VILLAGE("village", "how many", "population", "villagers", "neighbors", "neighbours", "who lives here"),
   GOLEM("golem", "iron golem", "who protects", "guard"),
   DANGER("zombie", "zombies", "monster", "monsters", "danger", "raid", "pillager", "pillagers", "creeper", "skeleton", "dangerous"),
   FRIENDS("friend", "friends", "best friend", "who do you like", "family"),
   NEWS("news", "gossip", "whats new", "anything new", "happening", "rumor", "rumour", "rumors", "heard anything", "any stories"),
   WEATHER("weather", "rain", "raining", "sunny", "storm", "thunder", "cloudy"),
   TIME("what time", "time is it", "night", "evening", "late"),
   JOKE("joke", "funny", "make me laugh", "tell me something funny"),
   FOOD("hungry", "food", "eat", "bread", "starving"),
   FEEL_GOOD("im good", "i am good", "im fine", "i am fine", "doing well", "im great", "im happy", "i am happy", "not bad", "pretty good", "good thanks",
      "fine thanks", "great thanks"),
   FEEL_BAD("im sad", "i am sad", "not good", "not great", "im tired", "i am tired", "terrible", "awful", "bad day", "im not ok", "lonely"),
   COMPLIMENT("thank you", "thanks", "thx", "nice", "beautiful", "love you", "awesome", "great job", "cool", "amazing", "kind", "lovely", "cute",
      "well done", "you rock", "youre great", "best villager"),
   WHY("why", "how come", "what happened"),
   YES("yes", "yeah", "yep", "sure", "ok", "okay", "please", "of course"),
   NO("no", "nope", "nah", "no thanks"),
   UNKNOWN();

   static final Set<String> GREETINGS = Set.of("hi", "hello", "hey", "howdy", "greetings", "good morning", "good evening", "good afternoon", "yo", "hiya",
      "heya", "hallo", "hola", "sup");
   private final String[] words;

   Intents(String... words) {
      this.words = words;
   }

   /** The text, lower case, its punctuation (but for apostrophes, dropped) gone, padded with spaces for whole-word search. */
   static String norm(String text) {
      String t = text.toLowerCase(Locale.ROOT).replace("'", "").replace("’", "");
      t = t.replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
      return " " + t + " ";
   }

   static boolean has(String norm, String word) {
      return norm.contains(" " + word + " ");
   }

   static boolean greets(String norm) {
      for (String g : GREETINGS) {
         if (has(norm, g)) {
            return true;
         }
      }

      return false;
   }

   static Intents of(String norm) {
      for (Intents i : values()) {
         for (String w : i.words) {
            if (has(norm, w)) {
               return i;
            }
         }
      }

      return UNKNOWN;
   }
}

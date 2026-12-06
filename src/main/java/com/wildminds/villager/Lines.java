package com.wildminds.villager;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.RandomSource;

/**
 * What villagers say, by situation. {player}, {friend}, {mob}, {name} are filled in as they are said ({name}: the
 * speaker's own). The tone of an opener (after the bar: + good, - bad, ~ sad, ! news, ? asking) picks the reply.
 */
public final class Lines {
   static final Map<String, String[]> BY = new HashMap<>();

   static {
      // greetings
      put("greet.friend", "Hello, {player}!", "Oh, {player}! Good to see you.", "Welcome back, {player}!", "Hey there, {player}.",
         "{player}! How have you been?", "Morning, {player}!", "Ah, my favourite customer!");
      put("greet.hero", "Our hero! Welcome, {player}!", "Look, it's {player}! You saved us!", "Hero of the village, welcome!",
         "Make way for {player}!");
      put("greet.cold", "Oh. It's you.", "Hmph.", "What do you want?", "Keep your distance, {player}.", "I haven't forgotten, {player}.");
      put("greet.stranger", "Hello, traveller.", "A new face!", "Haven't seen you around here before.", "Welcome to our village.",
         "Oh! Hello there.");
      put("eye", "Hm?", "Can I help you?", "Yes?", "...?", "Something on my face?", "Hello?");
      // being pushed about, startled
      put("crowd", "Excuse me.", "Pardon me.", "Oh! Sorry.", "Coming through!", "Mind your step.");
      put("crowd.cross", "Hey, watch it!", "Personal space, please!", "Must you stand on me?", "Do you mind?!", "Ugh. Again?");
      put("startled", "Whoa! Slow down!", "Careful!", "You nearly ran me over!", "Where's the fire?", "Eek!");
      put("wary", "Stay away from me!", "I know what you did.", "Don't come any closer.", "I'm watching you, {player}.", "Go away!");
      // danger
      put("danger.mob", "Help! A {mob}!", "{mob}! Run!", "Somebody help!", "Get inside, quick!", "Run for it!", "A {mob}! Hide!");
      put("danger.player", "Ow! Stop it!", "Help! {player} is attacking me!", "What are you doing?!", "Stop! Please!");
      put("warn", "Watch out!", "Everyone inside!", "Danger! Danger!", "Look out!");
      put("safe", "Phew... I'm safe here.", "Is it gone?", "I'll wait here.", "Shh... stay quiet.");
      put("witness", "Stop that!", "Leave {friend} alone!", "Help! Golem!", "How dare you!", "Monster!");
      put("mourn", "No... {friend}!", "Poor {friend}...", "Not {friend}!", "{friend}... why?");
      put("mourn.killer", "Murderer!", "{player}... how could you?", "You killed {friend}!");
      // trade
      put("thanks", "Pleasure doing business!", "Thank you kindly, {player}.", "Come again!", "A fine deal.", "Much obliged!",
         "Spend it wisely!");
      // the day
      put("sleep", "Zzz...", "Zzz... five more minutes...", "Mmm... emeralds...", "Zzz... zzz...");
      put("wake", "*yawn*", "Morning already?", "What a lovely morning.", "Up and at 'em!");
      put("bedtime", "Getting late. Off to bed.", "Time to head home.", "Goodnight, everyone!", "My bed is calling.");
      put("kid", "Tag! You're it!", "Can't catch me!", "Hehe!", "Wheee!", "Wait for me!", "I'm the fastest!");
      put("muse", "Hmm...", "I wonder...", "What was I doing?", "La la la...", "Hm hm hm...");
      // work, by trade
      put("job.farmer", "These crops won't harvest themselves.", "Carrots, potatoes, wheat...", "The soil is good this year.",
         "Come on, grow!");
      put("job.librarian", "Now where did I shelve that...", "Shh!", "So many books, so little time.", "Fascinating...");
      put("job.cleric", "...and may the light guide us.", "A pinch of redstone...", "The stars are restless tonight.");
      put("job.armorer", "Iron in, armour out.", "Hot work today.", "This plate needs another hammering.");
      put("job.weaponsmith", "Sharp. Very sharp.", "Balance is everything.", "Another blade done.");
      put("job.toolsmith", "A good tool is half the work.", "Where's my hammer?", "Steady... steady...");
      put("job.butcher", "Fresh cuts today!", "Nothing like a good stew.", "Smells delicious, if I say so myself.");
      put("job.fisherman", "The fish are biting!", "One day I'll catch the big one.", "Nice and quiet by the water.");
      put("job.fletcher", "Feathers everywhere...", "Straight as an arrow.", "Need more flint.");
      put("job.leatherworker", "Fine leather, this.", "Stitch, stitch, stitch...", "This will make a fine tunic.");
      put("job.mason", "Stone by stone.", "Measure twice, cut once.", "Solid work.");
      put("job.cartographer", "There's more to the map than this...", "North is... that way.", "Uncharted lands!");
      put("job.shepherd", "Wool, wool, wool.", "Such soft wool.", "Where did that sheep go?");
      put("job.baker", "Mmm, smell that crust.", "Knead, fold, knead...", "Don't open the oven too soon!", "Flour everywhere again.");
      put("job.carpenter", "Measure twice, cut once.", "Good straight grain, this.", "Where did I put my plane?", "Sawdust in my hair again.");
      put("job.beekeeper", "Easy, little ones...", "Bzz bzz... I talk to them, you know.", "Honey's flowing nicely.", "Ow! ...That's fine. That's fine.");
      put("job.miner", "Wash, swirl, look...", "Something shiny in this lot!", "Just gravel. Again.", "My back's not what it was.");
      put("job.lumberjack", "Good straight trunk, that one.", "Plant two for every one you fell.", "Mind your toes!", "Smells like pine. Lovely.");
      put("job.nitwit", "Duh...", "I like rocks.", "Is it lunchtime?", "Hehe... shiny.");
      put("job.none", "I should find some work.", "Maybe I'll be a farmer.", "Nothing to do...");
      // conversation openers
      put("weather.rain", "Rain again...|-", "My roof leaks when it rains like this.|-", "Good for the crops, I suppose.|+");
      put("weather.thunder", "Did you hear that thunder?|!", "I hate storms.|-", "The sky's angry tonight.|-");
      put("weather.clear", "Lovely weather today!|+", "What a fine day.|+", "Not a cloud in the sky.|+");
      put("morning", "Sleep well?|?", "Early start today.|+", "Smells like fresh bread somewhere.|+");
      put("evening", "Long day, wasn't it?|?", "Almost time for bed.|+", "The sunset's pretty tonight.|+");
      put("ask.job", "How's work going?|?", "Busy day?|?", "Got much done today?|?");
      put("gossip.good", "{player} traded with me today. Nice person.|+", "Have you met {player}? Very generous.|+",
         "{player} is always welcome here.|+");
      put("gossip.bad", "Watch out for {player}.|-", "I don't trust {player}.|-", "{player} hurt one of us, you know.|-");
      put("gossip.friend", "Have you seen {friend} lately?|?", "{friend} told me the funniest thing.|+", "I'm worried about {friend}.|~");
      put("news.death", "Did you hear about {friend}?|~", "I can't stop thinking about {friend}.|~");
      put("news.danger", "Did you see that {mob} earlier? Terrifying!|!", "I nearly didn't make it home today.|!");
      put("news.trade", "{player} bought my wares today!|+", "Business is good lately!|+");
      put("grief", "I still can't believe {friend} is gone.|~", "I miss {friend}.|~", "It's not the same without {friend}.|~");
      put("mood.cheerful", "I'm in such a good mood today!|+", "Life is good.|+", "I could dance!|+");
      put("mood.glum", "I'm so tired of it all.|~", "Some days are just grey.|~", "Nothing goes right.|~");
      put("mood.cross", "Some people have no manners.|-", "Don't get me started.|-", "Everyone's getting on my nerves.|-");
      put("golem", "I feel safer with the golem about.|+", "That golem never sleeps, does it?|?");
      // replies
      put("reply.+", "Indeed!", "Ha! Wonderful.", "Good to hear.", "That's lovely.", "I know, right?");
      put("reply.-", "Hm. Careful.", "That's terrible.", "I'll keep my distance.", "Ugh, I know.");
      put("reply.~", "Oh dear...", "I'm so sorry.", "There, there.", "It'll be all right.");
      put("reply.!", "Really?!", "No way!", "You don't say!", "Goodness!");
      put("reply.?", "Not bad, not bad.", "Can't complain.", "Busy as ever.", "Well enough, thanks.");
      put("reply.", "Mm-hm.", "True, true.", "Quite so.", "Yes...");
   }

   private Lines() {
   }

   public static void put(String key, String... lines) {
      BY.put(key, lines);
   }

   /** Whether there are lines for {@code key}. */
   public static boolean has(String key) {
      return BY.containsKey(key);
   }

   /** A line of {@code key}, its tone cut off (the tone is {@link #tone}). */
   static String pick(String key, RandomSource random) {
      String[] all = BY.get(key);
      if (all == null || all.length == 0) {
         return "...";
      }

      return all[random.nextInt(all.length)];
   }

   static String text(String picked) {
      int bar = picked.indexOf('|');
      return bar < 0 ? picked : picked.substring(0, bar);
   }

   static String tone(String picked) {
      int bar = picked.indexOf('|');
      return bar < 0 ? "" : picked.substring(bar + 1);
   }

   /** {@code line} with {@code vars} filled in (name, value, name, value...). */
   static String fill(String line, String... vars) {
      String out = line;
      for (int i = 0; i + 1 < vars.length; i += 2) {
         out = out.replace("{" + vars[i] + "}", vars[i + 1]);
      }

      return out;
   }
}

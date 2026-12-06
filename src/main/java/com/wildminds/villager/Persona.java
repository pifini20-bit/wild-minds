package com.wildminds.villager;

import com.wildminds.Config;
import com.wildminds.fauna.FaunaMind;
import com.wildminds.fauna.Representation;
import com.wildminds.fauna.Trait;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * Who a villager is, told to the language model that answers for it (LocalModel): its name and trade, its temper in
 * words, its mood and why, the time and the weather, the village about it, where its home and the bell are, its friends,
 * what has happened to it lately, what it thinks of the player talking and of others it knows; and how to answer (in
 * character, a sentence or two, never as a model), with the marks it may add to act: [FOLLOW], [STAY], [LIKE], [DISLIKE].
 */
public final class Persona {
   private Persona() {
   }

   public static String of(ServerLevel level, Villager v, ServerPlayer p) {
      FaunaMind mind = People.mind(v);
      String name = Names.of(v);
      String job = Voice.job(v);
      StringBuilder s = new StringBuilder();
      s.append("You are ").append(name).append(", ");
      s.append(v.isBaby() ? "a child" : job.equals("none") ? "a villager without a trade yet" : job.equals("nitwit") ? "the village simpleton"
         : "the village " + job).append(" in a small Minecraft village. Stay in character always.\n");
      s.append("Your nature: ").append(temper(mind)).append(".\n");
      s.append(com.wildminds.folk.Personality.persona(v));
      s.append(com.wildminds.folk.Landmarks.persona(level, v));
      s.append(com.wildminds.folk.Travelers.persona(v));
      if (Families.on()) {
         s.append(Families.persona(v)).append("\n");
      }

      if (com.wildminds.village.Realm.on()) {
         s.append(com.wildminds.village.Realm.persona(level, v));
      }

      if (com.wildminds.job.Practice.on()) {
         String practice = com.wildminds.job.Practice.persona(v);
         if (!practice.isEmpty()) {
            s.append(practice).append("\n");
         }
      }

      Mood mood = Voice.mood(v);
      String why = ChatTalk.why(v, mood, v.getRandom());
      s.append("Your mood now: ").append(mood.label.toLowerCase(Locale.ROOT)).append(". (").append(why).append(")\n");
      long t = level.getOverworldClockTime() % 24000L;
      s.append("It is ").append(t < 6000L ? "morning" : t < 12000L ? "afternoon" : t < 13000L ? "evening" : "night").append(", and ")
         .append(level.isThundering() ? "a thunderstorm rages" : level.isRaining() ? "it is raining" : "the weather is fine").append(".\n");
      int people = com.wildminds.folk.Folk.near(level, v.getBoundingBox().inflate(48.0), Villager::isAlive).size();
      boolean golem = !level.getEntitiesOfClass(IronGolem.class, v.getBoundingBox().inflate(48.0)).isEmpty();
      s.append("Your village has ").append(people).append(" villagers").append(golem ? " and an iron golem that guards it" : " and no golem").append(".\n");
      place(s, v, MemoryModuleType.HOME, "Your home");
      place(s, v, MemoryModuleType.MEETING_POINT, "The village bell");
      place(s, v, MemoryModuleType.JOB_SITE, "Your workstation");
      s.append(com.wildminds.job.Workshop.persona(v));
      List<String> friends = new ArrayList<>();
      List<String> others = new ArrayList<>();
      for (Representation r : mind.knowledge().all()) {
         if (r.name().isEmpty() || r.id().equals(p.getUUID()) || r.id().equals(v.getUUID())) {
            continue;
         }

         if (r.kin() && r.familiarity() > 0.3F) {
            friends.add(r.name());
         } else if (r.isPlayer() && others.size() < 4) {
            float bad = Math.max(r.alarm(), r.anger());
            others.add(r.name() + (bad > 0.25F ? " (you distrust them)" : r.familiarity() > 0.4F ? " (you like them)" : " (you barely know them)"));
         }
      }

      if (!friends.isEmpty()) {
         s.append("Your friends: ").append(String.join(", ", friends.subList(0, Math.min(5, friends.size())))).append(".\n");
      }

      if (!others.isEmpty()) {
         s.append("Travellers you know: ").append(String.join(", ", others)).append(".\n");
      }

      List<Life.Event> events = Life.of(v).events();
      if (!events.isEmpty()) {
         s.append("Lately: ");
         long now = level.getGameTime();
         for (int i = Math.max(0, events.size() - 4); i < events.size(); i++) {
            Life.Event e = events.get(i);
            s.append(event(e)).append(now - e.time() < 24000L ? " (today)" : " (some days ago)").append(i < events.size() - 1 ? "; " : ".\n");
         }
      }

      String player = p.getName().getString();
      s.append("You are talking with ").append(player).append(", a traveller. ");
      float regard = Greet.regard(v, p);
      Representation known = mind.knowledge().get(p.getUUID());
      float fam = known == null ? 0.0F : known.familiarity();
      if (p.hasEffect(net.minecraft.world.effect.MobEffects.HERO_OF_THE_VILLAGE)) {
         s.append("They are the Hero of the Village, who saved you all from a raid; you admire them. ");
      }

      s.append(regard < 0.0F ? "You distrust them and are curt with them. " : fam > 0.6F ? "They are a dear friend; you are warm with them. "
         : fam > 0.25F ? "You know them and like them. " : "You have only just met them. ");
      if (ChatTalk.following(v)) {
         s.append("You are following them at the moment. ");
      }

      s.append("\nAnswer as ").append(name).append(" speaking aloud: one or two short sentences, under ").append(Config.get.ai.maxWords)
         .append(" words. Plain speech only: no lists, no emojis, no actions in asterisks, no quotation marks, no name before your words. ")
         .append("Never say you are an AI, a model or a game character. You know only village life in this world; ")
         .append("about things beyond it, be puzzled or guess as a villager would.\n");
      s.append("If they ask you to follow or come with them and you are willing (you only follow people you like), end with [FOLLOW]. ")
         .append("If they ask you to stop following or to wait, end with [STAY]. ")
         .append("If what they say pleases you, end with [LIKE]; if it offends you, end with [DISLIKE].");
      return s.toString();
   }

   /** Its temper, in a few words. */
   static String temper(FaunaMind mind) {
      List<String> w = new ArrayList<>();
      w.add(mind.trait(Trait.SYMPATHY) > 0.65F ? "warm and chatty" : mind.trait(Trait.SYMPATHY) < 0.4F ? "reserved, a little gruff" : "friendly enough");
      w.add(mind.trait(Trait.ENERGY) > 0.65F ? "energetic" : mind.trait(Trait.ENERGY) < 0.35F ? "slow and easygoing" : "steady");
      w.add(mind.trait(Trait.BRAVERY) > 0.65F ? "brave" : mind.trait(Trait.BRAVERY) < 0.35F ? "timid" : "cautious");
      if (mind.trait(Trait.NERVOUSNESS) > 0.65F) {
         w.add("easily startled");
      }

      if (mind.trait(Trait.AGGRESSION) > 0.2F) {
         w.add("quick-tempered");
      }

      return String.join(", ", w);
   }

   static String event(Life.Event e) {
      return switch (e.type()) {
         case Life.TRADED -> e.who() + " traded with you";
         case Life.HURT -> e.who() + " hurt you";
         case Life.SAW_DEATH -> "you saw " + e.who() + " die";
         case Life.FRIEND_DIED -> "your friend " + e.who() + " died";
         case Life.CROWDED -> e.who() + " kept bumping into you";
         case Life.DANGER -> "a " + e.who() + " attacked the village";
         case Life.INSULTED -> e.who() + " was rude to you";
         case Life.PRAISED -> e.who() + " was kind to you";
         default -> e.type();
      };
   }

   static void place(StringBuilder s, Villager v, MemoryModuleType<GlobalPos> memory, String what) {
      var at = v.getBrain().getMemory(memory);
      if (at.isEmpty() || at.get().dimension() != v.level().dimension()) {
         return;
      }

      var pos = at.get().pos();
      double dx = pos.getX() + 0.5 - v.getX();
      double dz = pos.getZ() + 0.5 - v.getZ();
      int d = (int)Math.round(Math.sqrt(dx * dx + dz * dz));
      s.append(what).append(" is ").append(d < 3 ? "right here" : d + " blocks " + ChatTalk.compass(dx, dz) + " of where you stand").append(".\n");
   }

   /** The model's answer, made fit to say: its thinking and stray marks taken out, short; and the marks it asked for. */
   public record Said(String text, boolean follow, boolean stay, boolean like, boolean dislike) {
   }

   public static Said clean(String raw, String name) {
      // its thinking out: between the marks; before a closing mark alone (where its chat template began the thinking for
      // it, as Raon-1 Nano's and Qwen3's do); and an unfinished one
      String t = raw.replaceAll("(?s)<think>.*?</think>", "").replaceAll("(?s)^.*</think>", "").replaceAll("(?s)<think>.*", "");
      boolean follow = t.contains("[FOLLOW]");
      boolean stay = t.contains("[STAY]");
      boolean like = t.contains("[LIKE]");
      boolean dislike = t.contains("[DISLIKE]");
      t = t.replaceAll("\\[[A-Z]+\\]", "").replaceAll("\\*[^*]{0,80}\\*", "").replace("\"", "").replace("“", "").replace("”", "");
      // (its own name before its words, as some models write)
      t = t.replaceFirst("^\\s*" + java.util.regex.Pattern.quote(name) + "\\s*:\\s*", "");
      // (no emojis: characters the game's font has not)
      t = t.codePoints().filter(c -> c < 0x10000).collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
      t = t.replaceAll("\\s+", " ").trim();
      int cap = Config.get.ai.maxWords * 8;
      if (t.length() > cap) {
         int cut = Math.max(t.lastIndexOf(". ", cap), Math.max(t.lastIndexOf("! ", cap), t.lastIndexOf("? ", cap)));
         t = cut > cap / 3 ? t.substring(0, cut + 1) : t.substring(0, cap).trim() + "...";
      }

      return new Said(t, follow, stay, like, dislike);
   }
}

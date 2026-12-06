package com.wildminds.villager;

import com.wildminds.Config;
import com.wildminds.fauna.FaunaMind;
import com.wildminds.fauna.Representation;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import org.jspecify.annotations.Nullable;

/**
 * What villagers say, and when: their reactions (startled, a neighbour attacked before them, hurt), their small talk at
 * work, at play and at leisure, going to bed and waking, talking in their sleep, and their conversations (an opener
 * from their own life, a reply in its tone). Each line goes up as a bubble over their head (Speech).
 */
public final class Voice {
   private static final Map<Villager, Mood> MOODS = new WeakHashMap<>();
   private static final Map<Villager, String> WAS = new WeakHashMap<>();
   private static final Map<Villager, Map<UUID, Long>> STARTLED = new WeakHashMap<>();

   private Voice() {
   }

   static boolean on() {
      return People.on() && Config.get.villagers.dialogue;
   }

   /** Says a line of {@code key} (an ordinary line: not if it spoke a moment ago); returns what was said, or null. */
   static @Nullable String say(Villager v, String key, byte kind, String... vars) {
      if (!on()) {
         return null;
      }

      String picked = Lines.pick(com.wildminds.folk.Personality.key(v, key), v.getRandom());
      String text = Lines.fill(Lines.text(picked), with(v, vars));
      return Speech.say(v, kind, Component.literal(text), ticks(text)) ? picked : null;
   }

   /** Says a line of {@code key} now, over whatever it was saying (a shout, a conversation's turn). */
   static @Nullable String force(Villager v, String key, byte kind, String... vars) {
      if (!on()) {
         return null;
      }

      String picked = Lines.pick(com.wildminds.folk.Personality.key(v, key), v.getRandom());
      String text = Lines.fill(Lines.text(picked), with(v, vars));
      Speech.force(v, kind, Component.literal(text), ticks(text), 0);
      return picked;
   }

   private static String[] with(Villager v, String... vars) {
      String[] out = new String[vars.length + 2];
      out[0] = "name";
      out[1] = Names.of(v);
      System.arraycopy(vars, 0, out, 2, vars.length);
      return out;
   }

   /** How long a line stays up: long enough to read. */
   static int ticks(String text) {
      return Math.min(140, 40 + text.length() * 2);
   }

   // ---- what it notices (its mind's senses)

   static final FaunaMind.Senses SENSES = new FaunaMind.Senses() {
      @Override
      public void startled(FaunaMind mind, LivingEntity by) {
         if (mind.body() instanceof com.wildminds.folk.WildFolk v && by instanceof Player p) {
            Map<UUID, Long> last = STARTLED.computeIfAbsent(v, k -> new HashMap<>());
            long now = v.level().getGameTime();
            if (now - last.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) > 200L) {
               last.put(p.getUUID(), now);
               force(v, "startled", Net.SHOUT, "player", p.getName().getString());
            }
         }
      }

      @Override
      public void witnessed(FaunaMind mind, LivingEntity victim, LivingEntity attacker) {
         if (mind.body() instanceof com.wildminds.folk.WildFolk v && attacker instanceof Player && !Speech.spokeWithin(v, 60)) {
            force(v, "witness", Net.SHOUT, "friend", Names.call(victim), "player", attacker.getName().getString());
         }
      }

      @Override
      public void hurt(FaunaMind mind, @Nullable LivingEntity by) {
         if (mind.body() instanceof com.wildminds.folk.WildFolk v && by != null) {
            Life.of(v).note(Life.HURT, Names.call(by), v.level().getGameTime());
         }
      }
   };

   // ---- its day (Perceive, every tick)

   static void tick(ServerLevel level, Villager v) {
      if (v.tickCount % 40 == 0) {
         MOODS.put(v, Mood.of(level, v));
      }

      if (!on()) {
         return;
      }

      RandomSource random = v.getRandom();
      double chatter = Config.get.villagers.chatter;
      var brain = v.getBrain();
      String now = v.isSleeping() ? "sleep" : brain.getActiveNonCoreActivity().map(a -> a.getName()).orElse("");
      String was = WAS.put(v, now);
      if (was != null && !was.equals(now)) {
         if ("sleep".equals(was)) {
            say(v, "wake", Net.SPEECH);
         } else if (now.equals(Activity.REST.getName()) && random.nextFloat() < 0.6F) {
            say(v, "bedtime", Net.SPEECH);
         }
      }

      if (chatter <= 0.0 || Conversations.of(v) != null || v.isTrading()) {
         return;
      }

      if (v.isSleeping()) {
         if (random.nextFloat() < chatter / 300.0) {
            say(v, "sleep", Net.THOUGHT);
         }
      } else if (v.isBaby()) {
         if (now.equals(Activity.PLAY.getName()) && random.nextFloat() < chatter / 250.0) {
            say(v, "kid", Net.SPEECH);
         }
      } else if (now.equals(Activity.WORK.getName())) {
         if (random.nextFloat() < chatter / 1500.0) {
            say(v, "job." + job(v), Net.SPEECH);
         }
      } else if (now.equals(Activity.IDLE.getName()) && random.nextFloat() < chatter / 3000.0) {
         say(v, "muse", Net.THOUGHT);
      }
   }

   /** Its mood (as last worked out, every two seconds). */
   public static Mood mood(Villager v) {
      return MOODS.getOrDefault(v, Mood.CONTENT);
   }

   /** Its trade's name ("farmer"; "none" without one). */
   static String job(Villager v) {
      String path = v.getVillagerData().profession().unwrapKey().map(k -> k.identifier().getPath()).orElse("none");
      return Lines.BY.containsKey("job." + path) ? path : "none";
   }

   // ---- conversation

   /** An opener for {@code v} to say to {@code o}: from its own life, its friends, the players it knows, the day. */
   static String opener(ServerLevel level, Villager v, Villager o) {
      RandomSource random = v.getRandom();
      FaunaMind mind = People.mind(v);
      Life life = Life.of(v);
      long now = level.getGameTime();
      List<String[]> options = new ArrayList<>();
      List<Float> weights = new ArrayList<>();
      Life.Event lost = life.latest(Life.FRIEND_DIED, 24000L, now);
      if (lost != null) {
         add(options, weights, 5.0F, "grief", "friend", lost.who());
      }

      Life.Event death = life.latest(Life.SAW_DEATH, 12000L, now);
      if (death != null) {
         add(options, weights, 3.0F, "news.death", "friend", death.who());
      }

      Life.Event danger = life.latest(Life.DANGER, 12000L, now);
      if (danger != null) {
         add(options, weights, 2.0F, "news.danger", "mob", danger.who());
      }

      Life.Event trade = life.latest(Life.TRADED, 24000L, now);
      if (trade != null) {
         add(options, weights, 1.5F, "news.trade", "player", trade.who());
      }

      Representation liked = null;
      Representation feared = null;
      Representation friend = null;
      for (Representation r : mind.knowledge().all()) {
         if (r.name().isEmpty()) {
            continue;
         }

         if (r.isPlayer()) {
            if (Math.max(r.alarm(), r.anger()) > 0.25F && (feared == null || r.alarm() + r.anger() > feared.alarm() + feared.anger())) {
               feared = r;
            } else if (r.familiarity() > 0.3F && (liked == null || r.familiarity() > liked.familiarity())) {
               liked = r;
            }
         } else if (r.kin() && r.familiarity() > 0.3F && !r.id().equals(o.getUUID()) && (friend == null || random.nextBoolean())) {
            friend = r;
         }
      }

      if (feared != null) {
         add(options, weights, 3.0F, "gossip.bad", "player", feared.name());
      }

      if (liked != null) {
         add(options, weights, 1.5F, "gossip.good", "player", liked.name());
      }

      if (friend != null) {
         add(options, weights, 1.0F, "gossip.friend", "friend", friend.name());
      }

      add(options, weights, 1.5F, level.isThundering() ? "weather.thunder" : level.isRaining() ? "weather.rain" : "weather.clear");
      long time = level.getOverworldClockTime() % 24000L;
      if (time < 3000L) {
         add(options, weights, 1.0F, "morning");
      } else if (time > 10500L) {
         add(options, weights, 1.0F, "evening");
      }

      add(options, weights, 1.0F, "ask.job");
      Mood mood = mood(v);
      if (mood == Mood.CHEERFUL || mood == Mood.GLUM || mood == Mood.CROSS) {
         add(options, weights, 1.5F, "mood." + mood.name().toLowerCase(java.util.Locale.ROOT));
      }

      if (!level.getEntitiesOfClass(IronGolem.class, v.getBoundingBox().inflate(24.0)).isEmpty()) {
         add(options, weights, 0.5F, "golem");
      }

      float total = 0.0F;
      for (float w : weights) {
         total += w;
      }

      float pick = random.nextFloat() * total;
      for (int i = 0; i < options.size(); i++) {
         pick -= weights.get(i);
         if (pick <= 0.0F || i == options.size() - 1) {
            String[] o2 = options.get(i);
            String[] vars = new String[o2.length - 1];
            System.arraycopy(o2, 1, vars, 0, vars.length);
            String said = force(v, o2[0], Net.SPEECH, vars);
            return said == null ? "" : Lines.tone(said);
         }
      }

      return "";
   }

   private static void add(List<String[]> options, List<Float> weights, float weight, String key, String... vars) {
      String[] o = new String[vars.length + 1];
      o[0] = key;
      System.arraycopy(vars, 0, o, 1, vars.length);
      options.add(o);
      weights.add(weight);
   }

   /** {@code v}'s answer to an opener of {@code tone}. */
   static void reply(Villager v, String tone) {
      force(v, "reply." + tone, Net.SPEECH);
   }
}

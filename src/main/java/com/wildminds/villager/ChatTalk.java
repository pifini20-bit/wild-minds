package com.wildminds.villager;

import com.wildminds.Config;
import com.wildminds.ai.LocalModel;
import com.wildminds.liveengine.FaunaMind;
import com.wildminds.liveengine.Representation;
import com.wildminds.liveengine.Trait;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Talking with villagers in chat. What a player says in chat is said to a villager when they call it by name (within
 * 24 blocks), look at one (within 8), name one, or have just been talking with one; it stops, turns to them, thinks a moment (a
 * "..." over its head), and answers: in a bubble, and in chat to those near. What it answers comes from what it is and
 * knows: its name and trade, its mood and why, its friends and the players it knows (and what it thinks of them, of the
 * one talking too), what has happened to it, where its home, the bell and its work are from here, the village about.
 * Kind words warm it to a player (and lower its prices a little, the game's own gossip); rude ones make it cross (and
 * raise them), and three in a row and it will not talk. It follows a player it likes who asks it to. A conversation
 * ends with goodbye, or after twenty seconds of silence, or when they part.
 */
public final class ChatTalk {
   static final double LOOK_REACH = 8.0;
   static final double NAME_REACH = 24.0;
   static final double HEARD_WITHIN = 16.0;
   static final long QUIET = 400L;
   private static final Map<Villager, Session> SESSIONS = new WeakHashMap<>();
   private static final List<Pending> PENDING = new ArrayList<>();

   /** One villager's conversation with one player. */
   static final class Session {
      final UUID player;
      long last;
      @Nullable String awaiting;
      long followUntil;
      int rudeness;
      int exchanges;
      int wakeTries;
      /** The conversation so far, for the language model (what they said, what it answered). */
      final List<LocalModel.Line> history = new ArrayList<>();
      /** Waiting for the model's answer; what was said meanwhile, to answer next. */
      boolean waiting;
      @Nullable String queued;
      /** What was said last, as written (sums need its signs). */
      String lastText = "";

      Session(UUID player, long now) {
         this.player = player;
         this.last = now;
      }
   }

   /** An answer on its way (after a moment's thought). */
   record Pending(Villager v, ServerPlayer p, String text, long at) {
   }

   private ChatTalk() {
   }

   static boolean on() {
      return People.on() && Config.get.villagers.chat;
   }

   /** The player {@code v} is talking with, if anyone (and that conversation still going). */
   public static @Nullable ServerPlayer talkingWith(Villager v) {
      Session s = SESSIONS.get(v);
      if (s == null || !(v.level() instanceof ServerLevel level)) {
         return null;
      }

      return level.getServer().getPlayerList().getPlayer(s.player);
   }

   public static boolean following(Villager v) {
      Session s = SESSIONS.get(v);
      return s != null && s.followUntil > v.level().getGameTime();
   }

   // ---- hearing

   /** {@code p} said {@code text} in chat: if it is said to a villager, that villager will answer. */
   public static void heard(ServerPlayer p, String text) {
      if (!on() || p.isSpectator() || text.startsWith("/")) {
         return;
      }

      String norm = Intents.norm(text);
      Villager v = addressed(p, norm);
      if (v == null) {
         return;
      }

      long now = p.level().getGameTime();
      Session s = SESSIONS.get(v);
      if (s == null || !s.player.equals(p.getUUID())) {
         s = new Session(p.getUUID(), now);
         SESSIONS.put(v, s);
      }

      s.last = now;
      s.exchanges++;
      s.lastText = text;
      // (a talk with a neighbour is broken off: someone is speaking to it)
      Conversations.end(v);
      // a moment's thought
      Speech.force(v, Net.THOUGHT, Component.literal("..."), 30, 0);
      Intents intent = Intents.of(norm);
      if (intent == Intents.GIFT && !v.isSleeping() && !v.isBaby() && com.wildminds.job.Requests.handed(v, p, p.getMainHandItem())) {
         // what it asked for, handed over (Requests): taken, paid for, thanked
         return;
      }

      if (intent == Intents.GIFT && !v.isSleeping() && !v.isBaby() && com.wildminds.village.Growth.handed(v, p, p.getMainHandItem())) {
         // wood or stone for the house it is building: taken, with thanks
         return;
      }

      if (intent == Intents.GIFT && !v.isSleeping() && !v.isBaby()) {
         // a gift, handed over for real (Gifts): its answer comes when it has it
         var held = p.getMainHandItem();
         if (!held.isEmpty()) {
            var one = held.copyWithCount(1);
            if (!p.getAbilities().instabuild) {
               held.shrink(1);
            }

            Gifts.toss(v, p, one);
            return;
         }
      }

      if (!v.isSleeping() && !v.getBrain().isActive(Activity.PANIC) && s.rudeness < 3) {
         // where it lives, its kingdom and who rules it; asked to knight them
         String realm = com.wildminds.village.Realm.heard((ServerLevel)v.level(), v, norm);
         if (realm == null) {
            realm = com.wildminds.village.Crown.heard((ServerLevel)v.level(), v, p, norm);
         }

         if (realm == null) {
            // whose land this is, how far it reaches; a plot of it, bought
            realm = com.wildminds.village.Land.heard((ServerLevel)v.level(), v, p, norm);
         }

         if (realm == null) {
            // what lies about it: its landmark, a camp of bandits, a ruin
            realm = com.wildminds.village.Wilds.heard((ServerLevel)v.level(), v, norm);
         }

         if (realm != null) {
            PENDING.add(new Pending(v, p, realm, now + 15L + Math.min(30L, realm.length() / 3L)));
            s.history.add(new LocalModel.Line("user", text));
            s.history.add(new LocalModel.Line("assistant", realm));
            return;
         }

         // what it needs, when asked
         String needs = com.wildminds.job.Requests.heard(v, norm);
         if (needs != null) {
            PENDING.add(new Pending(v, p, needs, now + 15L + Math.min(30L, needs.length() / 3L)));
            return;
         }

         // its family, when asked
         String family = Families.heard(v, norm);
         if (family != null) {
            PENDING.add(new Pending(v, p, family, now + 15L + Math.min(30L, family.length() / 3L)));
            s.history.add(new LocalModel.Line("user", text));
            s.history.add(new LocalModel.Line("assistant", family));
            return;
         }

         // its work: ordering something, what it makes, how an order is coming along (answered as it is, model or not)
         String work = com.wildminds.job.Orders.heard(v, p, text, norm);
         if (work != null) {
            PENDING.add(new Pending(v, p, work, now + 15L + Math.min(30L, work.length() / 3L)));
            s.history.add(new LocalModel.Line("user", text));
            s.history.add(new LocalModel.Line("assistant", work));
            return;
         }
      }

      if (LocalModel.usable() && !v.isSleeping() && !v.getBrain().isActive(Activity.PANIC) && s.rudeness < 3) {
         // anything at all: the language model answers, as this villager
         if (s.waiting) {
            s.queued = s.queued == null ? text : s.queued + " " + text;
         } else {
            ask(v, p, s, text, norm);
         }

         return;
      }

      hint(p);
      String answer = answer(v, p, norm, s);
      if (answer != null) {
         long delay = 15L + Math.min(35L, answer.length() / 2L);
         PENDING.add(new Pending(v, p, answer, now + delay));
         s.history.add(new LocalModel.Line("user", text));
         s.history.add(new LocalModel.Line("assistant", answer));
      }
   }

   // ---- the language model

   /** Asks the model for {@code v}'s answer to {@code text}; said when it comes (its own words if it does not). */
   static void ask(Villager v, ServerPlayer p, Session s, String text, String norm) {
      s.waiting = true;
      ServerLevel level = (ServerLevel)v.level();
      List<LocalModel.Line> lines = new ArrayList<>();
      lines.add(new LocalModel.Line("system", Persona.of(level, v, p)));
      int from = Math.max(0, s.history.size() - 12);
      lines.addAll(s.history.subList(from, s.history.size()));
      lines.add(new LocalModel.Line("user", text));
      MinecraftServer server = level.getServer();
      LocalModel.chat(lines).thenAccept(raw -> server.execute(() -> answered(v, p, s, text, norm, raw)));
   }

   /** The model answered (or did not: null): it is said, and what it asked for done. */
   static void answered(Villager v, ServerPlayer p, Session s, String text, String norm, @Nullable String raw) {
      s.waiting = false;
      if (!v.isAlive()) {
         return;
      }

      String line;
      s.lastText = text;
      Persona.Said said = raw == null ? null : Persona.clean(raw, Names.of(v));
      if (said == null || said.text().isBlank()) {
         line = answer(v, p, norm, s);
      } else {
         line = said.text();
         act(v, p, s, said);
      }

      if (line != null) {
         say(v, line);
         s.history.add(new LocalModel.Line("user", text));
         s.history.add(new LocalModel.Line("assistant", line));
      }

      if (Intents.of(norm) == Intents.BYE) {
         SESSIONS.remove(v);
         return;
      }

      if (s.queued != null && p.isAlive()) {
         String next = s.queued;
         s.queued = null;
         ask(v, p, s, next, Intents.norm(next));
      }
   }

   /** What the model asked for: following, staying, warming to them, or being offended. */
   static void act(Villager v, ServerPlayer p, Session s, Persona.Said said) {
      long now = v.level().getGameTime();
      FaunaMind mind = People.mind(v);
      mind.knowledge().feel(mind, p, 0.0F, 0.0F);
      Representation known = mind.knowledge().get(p.getUUID());
      if (said.follow() && Greet.regard(v, p) >= 0.0F) {
         s.followUntil = now + 600L;
      }

      if (said.stay()) {
         s.followUntil = 0L;
      }

      if (said.like() && known != null) {
         known.befriend(0.04F);
         Life life = Life.of(v);
         if (!life.within(Life.PRAISED, 1200L, now)) {
            v.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 2);
         }

         life.note(Life.PRAISED, p.getName().getString(), now);
      }

      if (said.dislike()) {
         s.rudeness++;
         mind.knowledge().feel(mind, p, 0.0F, 0.12F);
         v.getGossips().add(p.getUUID(), GossipType.MINOR_NEGATIVE, 3);
         v.setUnhappyCounter(40);
         Life.of(v).note(Life.INSULTED, p.getName().getString(), now);
      }
   }

   /** Something said to {@code v} outside chat (a gift handed over), and its answer: kept in their conversation. */
   static void remember(Villager v, @Nullable ServerPlayer p, String what, String answer) {
      Session s = SESSIONS.get(v);
      if (p != null && s != null && s.player.equals(p.getUUID())) {
         s.history.add(new LocalModel.Line("user", what));
         s.history.add(new LocalModel.Line("assistant", answer));
      }
   }

   private static final java.util.Set<UUID> HINTED = new java.util.HashSet<>();

   /** Once, to a player talking with villagers while a model is set but not ready: why, and what to do. */
   static void hint(ServerPlayer p) {
      LocalModel.State st = LocalModel.state();
      if (st == LocalModel.State.OFF || st == LocalModel.State.READY || !HINTED.add(p.getUUID())) {
         return;
      }

      String msg = switch (st) {
         case DOWNLOADING -> "Wild Minds: downloading the villagers' language model (" + Config.get.ai.model + ", " + LocalModel.progress()
            + ")... until it is ready they answer in their own words.";
         case NO_MODEL -> "Wild Minds: the model " + Config.get.ai.model + " is not on your model server. Run: ollama pull " + Config.get.ai.model;
         default -> "Wild Minds: villagers can answer anything with a local language model, but none answers at " + Config.get.ai.url
            + ". Install Ollama (ollama.com) and start it; Wild Minds downloads the model itself. Until then they answer in their own words.";
      };
      p.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
   }

   /**
    * Whom {@code p} is talking to: one called by name at the start ("Bram, ..." or "hey Bram ..."); else the Sovereign, near
    * and called so ("Your Majesty, ..."); else the one they look at; else one named anywhere in it; else the one they were
    * talking with.
    */
   static @Nullable Villager addressed(ServerPlayer p, String norm) {
      ServerLevel level = p.level();
      Villager called = null;
      Villager named = null;
      String[] words = norm.trim().split(" ");
      for (Villager v : level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(NAME_REACH), Villager::isAlive)) {
         String n = Intents.norm(Names.of(v)).trim();
         if (!Intents.has(norm, n)) {
            continue;
         }

         boolean first = words.length > 0 && words[0].equals(n) || words.length > 1 && Intents.GREETINGS.contains(words[0]) && words[1].equals(n);
         if (first && (called == null || v.distanceTo(p) < called.distanceTo(p))) {
            called = v;
         } else if (named == null || v.distanceTo(p) < named.distanceTo(p)) {
            named = v;
         }
      }

      if (called != null) {
         return called;
      }

      // "Your Majesty, ...": the Sovereign, if one is near
      if (Intents.has(norm, "your majesty") || Intents.has(norm, "your grace") || Intents.has(norm, "my liege") || Intents.has(norm, "sovereign")) {
         Villager sovereign = null;
         for (Villager v : level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(NAME_REACH), Villager::isAlive)) {
            String office = com.wildminds.village.Crown.office(level, v);
            if (office != null && office.startsWith("Sovereign") && (sovereign == null || v.distanceTo(p) < sovereign.distanceTo(p))) {
               sovereign = v;
            }
         }

         if (sovereign != null) {
            return sovereign;
         }
      }

      // the one they are talking with, still in their sight line (others may step between): it keeps the conversation
      Vec3 eye = p.getEyePosition();
      Vec3 end = eye.add(p.getViewVector(1.0F).scale(LOOK_REACH));
      for (var e : SESSIONS.entrySet()) {
         Villager v = e.getKey();
         if (e.getValue().player.equals(p.getUUID()) && v.isAlive() && v.level() == level && level.getGameTime() - e.getValue().last < QUIET
            && v.getBoundingBox().inflate(0.5).clip(eye, end).isPresent()) {
            return v;
         }
      }

      Villager looked = lookedAt(p, LOOK_REACH);
      if (looked != null) {
         return looked;
      }

      if (named != null) {
         return named;
      }

      for (var e : SESSIONS.entrySet()) {
         Villager v = e.getKey();
         if (e.getValue().player.equals(p.getUUID()) && v.isAlive() && v.level() == level && v.distanceTo(p) < LOOK_REACH
            && level.getGameTime() - e.getValue().last < QUIET) {
            return v;
         }
      }

      return null;
   }

   /** The villager {@code p} looks at, within {@code reach}, if any. */
   static @Nullable Villager lookedAt(ServerPlayer p, double reach) {
      Vec3 eye = p.getEyePosition();
      Vec3 end = eye.add(p.getViewVector(1.0F).scale(reach));
      Villager looked = null;
      double best = Double.MAX_VALUE;
      for (Villager v : p.level().getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(reach), Villager::isAlive)) {
         var hit = v.getBoundingBox().inflate(0.3).clip(eye, end);
         if (hit.isPresent() && hit.get().distanceToSqr(eye) < best && v.hasLineOfSight(p)) {
            best = hit.get().distanceToSqr(eye);
            looked = v;
         }
      }

      return looked;
   }

   // ---- each tick: answers given, conversations ended

   public static void tick(MinecraftServer server) {
      for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
         Pending a = it.next();
         if (!a.v.isAlive() || a.v.level().getGameTime() >= a.at) {
            it.remove();
            if (a.v.isAlive()) {
               say(a.v, a.text);
            }
         }
      }

      for (var e : SESSIONS.entrySet()) {
         // still thinking (the model at work): the "..." stays up
         if (e.getValue().waiting && e.getKey().level().getGameTime() % 25L == 0L) {
            Speech.force(e.getKey(), Net.THOUGHT, Component.literal("..."), 30, 0);
         }
      }

      SESSIONS.entrySet().removeIf(e -> {
         Villager v = e.getKey();
         Session s = e.getValue();
         ServerPlayer p = server.getPlayerList().getPlayer(s.player);
         return !v.isAlive() || p == null || p.level() != v.level() || p.distanceTo(v) > (s.followUntil > v.level().getGameTime() ? 32.0 : 12.0)
            || v.level().getGameTime() - s.last > (s.followUntil > v.level().getGameTime() ? s.followUntil - s.last : QUIET);
      });
   }

   /** Tests (and anything else on the server) hear every answer a villager gives in a conversation. */
   public static final List<java.util.function.BiConsumer<Villager, String>> ANSWERED = new ArrayList<>();

   /** Says something in its own voice: over its head, and in chat to those near (its work, a gift's thanks...). */
   public static void speak(Villager v, String text) {
      say(v, text);
   }

   /** Says an answer: over its head, and in chat to those near. */
   static void say(Villager v, String text) {
      for (var l : ANSWERED) {
         l.accept(v, text);
      }

      Speech.force(v, Net.SPEECH, Component.literal(text), Voice.ticks(text) + 20, 0);
      v.playSound(SoundEvents.VILLAGER_AMBIENT, 0.8F, v.getVoicePitch());
      if (!Config.get.villagers.chatLines || !(v.level() instanceof ServerLevel level)) {
         return;
      }

      Component line = Component.literal(Names.of(v)).withStyle(ChatFormatting.GOLD)
         .append(Component.literal(" (").withStyle(ChatFormatting.DARK_GRAY)).append(com.wildminds.job.Workshop.job(v).copy().withStyle(ChatFormatting.GRAY))
         .append(Component.literal("): ").withStyle(ChatFormatting.DARK_GRAY)).append(Component.literal(text).withStyle(ChatFormatting.WHITE));
      for (ServerPlayer p : level.players()) {
         if (p.distanceTo(v) < HEARD_WITHIN) {
            p.sendSystemMessage(line);
         }
      }
   }

   // ---- answering

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }

   /** What {@code v} answers {@code p}, who said {@code norm} (null: nothing). */
   static @Nullable String answer(Villager v, ServerPlayer p, String norm, Session s) {
      ServerLevel level = (ServerLevel)v.level();
      RandomSource r = v.getRandom();
      FaunaMind mind = People.mind(v);
      Representation known = mind.knowledge().get(p.getUUID());
      String name = Names.of(v);
      String player = p.getName().getString();
      String job = Voice.job(v);
      Mood mood = Voice.mood(v);
      float regard = Greet.regard(v, p);
      long now = level.getGameTime();
      Intents intent = Intents.of(norm);
      boolean greets = Intents.greets(norm);
      String hello = greets && s.exchanges <= 1 ? pick(r, "Hello! ", "Oh, hello! ", "Hi there! ", "Greetings! ") : "";
      // talking with it, it comes to know them
      mind.knowledge().feel(mind, p, 0.0F, 0.0F);
      known = mind.knowledge().get(p.getUUID());
      if (known != null) {
         known.befriend(0.01F);
      }

      // asleep: it murmurs; pressed, it wakes, cross
      if (v.isSleeping()) {
         if (++s.wakeTries < 3) {
            return pick(r, "Zzz... hm? ...zzz", "Mmm... five more minutes...", "Zzz...");
         }

         v.stopSleeping();
         s.wakeTries = 0;
         v.setUnhappyCounter(40);
         return pick(r, "What?! I was sleeping!", "Do you know what time it is?!", "Can't a villager get some sleep?");
      }

      if (v.getBrain().isActive(Activity.PANIC)) {
         return pick(r, "Not now! Run!", "Can't you see there's danger?!", "Help! Get inside!");
      }

      // rude three times running: it will not talk
      if (s.rudeness >= 3 && intent != Intents.COMPLIMENT) {
         return pick(r, "I'm not talking to you.", "Hmph.", "Go away.");
      }

      if (v.isBaby()) {
         return kid(v, r, intent, greets, player);
      }

      String about = aboutSomeone(v, norm, p);
      if (about != null && intent != Intents.BYE && intent != Intents.INSULT) {
         return hello + about;
      }

      // what it understands exactly (sums, names, likings, favourites)
      String exact = Ramble.precise(v, player, p.getUUID(), s.lastText, norm, r);
      if (exact != null) {
         return hello + exact;
      }

      // an answer to what it asked
      String awaited = s.awaiting;
      s.awaiting = null;
      if (awaited != null) {
         String back = replyTo(awaited, intent, v, p, r, s);
         if (back != null) {
            return back;
         }
      }

      switch (intent) {
         case BYE -> {
            if (known != null) {
               known.befriend(0.02F);
            }

            SESSIONS.remove(v);
            return regard < 0.0F ? pick(r, "Good riddance.", "Finally.") : pick(r, "Goodbye, " + player + "!", "Take care!", "See you around!",
               "Safe travels, " + player + ".", "Come back soon!");
         }
         case INSULT -> {
            s.rudeness++;
            mind.knowledge().feel(mind, p, 0.0F, 0.15F);
            if (known != null) {
               known.befriend(-0.08F);
            }

            v.getGossips().add(p.getUUID(), GossipType.MINOR_NEGATIVE, 5);
            v.setUnhappyCounter(40);
            v.playSound(SoundEvents.VILLAGER_NO, 1.0F, v.getVoicePitch());
            Life.of(v).note(Life.INSULTED, player, now);
            return pick(r, "How rude!", "Well, I never!", "Excuse me?!", "That's not very nice.", "Hmph! Same to you.");
         }
         case COMPLIMENT -> {
            s.rudeness = 0;
            if (known != null) {
               known.befriend(0.05F);
            }

            Life life = Life.of(v);
            if (!life.within(Life.PRAISED, 1200L, now)) {
               v.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 3);
            }

            life.note(Life.PRAISED, player, now);
            return pick(r, "Oh, thank you!", "You're too kind!", "Aw, that made my day.", "Why, thank you, " + player + "!", "Hehe, stop it!");
         }
         case GIFT -> {
            return pick(r, "A gift? Your hands are empty!", "...Is it invisible?");
         }
         case MARRY -> {
            return pick(r, "Ha! I hardly know you.", "Oh my! Let's start with trading, shall we?", "I'm married to my work.");
         }
         case NAME -> {
            s.awaiting = "name_back";
            return hello + "I'm " + name + (job.equals("none") || job.equals("nitwit") ? "." : ", the " + job + ".") + pick(r, " And you?", " Nice to meet you!",
               " What brings you here?");
         }
         case HOW -> {
            s.awaiting = "how_back";
            return hello + how(v, mood, r) + pick(r, " And you?", " How about you?", "");
         }
         case WHY -> {
            return why(v, mood, r);
         }
         case OPINION_ME -> {
            return opinionOf(v, p, known, regard, r);
         }
         case FOLLOW -> {
            boolean willing = regard > 0.0F || known != null && known.familiarity() >= 0.25F || v.getPlayerReputation(p) >= 5;
            if (!willing) {
               return pick(r, "Why would I follow you?", "I don't even know you.", "No thanks.");
            }

            s.followUntil = now + 600L;
            return pick(r, "Lead the way!", "Right behind you.", "Alright, where are we going?", "Coming!");
         }
         case STAY -> {
            s.followUntil = 0L;
            return pick(r, "I'll wait here.", "Alright, I'll stay.", "Okay.");
         }
         case HOME -> {
            return place(v, p, MemoryModuleType.HOME, "My home is ", "I don't have a home yet... Know of a free bed?", r);
         }
         case BELL -> {
            return place(v, p, MemoryModuleType.MEETING_POINT, "The bell is ", "We don't have a bell here, sadly.", r);
         }
         case WORKPLACE -> {
            return place(v, p, MemoryModuleType.JOB_SITE, "I work ", "I don't have a workstation.", r);
         }
         case TRADE -> {
            if (job.equals("none") || job.equals("nitwit")) {
               return "I've nothing to trade, sorry.";
            }

            return regard < 0.0F ? "I suppose I'll trade... but don't try anything." : pick(r, "Right-click me and have a look at my wares!",
               "Always happy to trade. Take a look!", "I've got just the thing for you. Right-click me!");
         }
         case JOB -> {
            s.awaiting = "trade_offer";
            return hello + jobTalk(job, r);
         }
         case VILLAGE -> {
            int people = level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(48.0), Villager::isAlive).size();
            int golems = level.getEntitiesOfClass(IronGolem.class, v.getBoundingBox().inflate(48.0)).size();
            return "There are " + people + " of us about" + (golems == 0 ? ", and no golem... I worry sometimes." : golems == 1 ? ", and a golem keeping watch."
               : ", and " + golems + " golems keeping watch.") + pick(r, " It's a good place.", " Quiet, mostly.", " We get by.");
         }
         case GOLEM -> {
            boolean golem = !level.getEntitiesOfClass(IronGolem.class, v.getBoundingBox().inflate(48.0)).isEmpty();
            return golem ? pick(r, "Our golem keeps us safe. Don't make it angry!", "The golem? Big, quiet, dependable.")
               : "We have no golem. If enough of us are frightened together, one might come...";
         }
         case DANGER -> {
            boolean near = !level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, v.getBoundingBox().inflate(24.0), m -> m instanceof Enemy).isEmpty();
            return near ? pick(r, "There's something out there right now! Be careful!", "I heard something... stay close.")
               : pick(r, "Stay inside at night, that's my advice.", "Zombies come at night. Lock your doors.", "Pillagers are the worst. Watch for raids.");
         }
         case FRIENDS -> {
            return friends(v, mind, r);
         }
         case NEWS -> {
            return news(v, mind, r, now);
         }
         case WEATHER -> {
            return level.isThundering() ? pick(r, "This storm frightens me.", "Thunder! I'm staying in.") : level.isRaining()
               ? pick(r, "Rain, rain, go away...", "Good for the crops, at least.") : pick(r, "Lovely day, isn't it?", "Not a cloud in the sky!");
         }
         case TIME -> {
            long t = level.getOverworldClockTime() % 24000L;
            return t < 6000L ? "It's morning. Busy time!" : t < 12000L ? "Afternoon. The day's going by." : t < 13000L ? "Evening. Almost bedtime."
               : "It's night! You should be inside.";
         }
         case JOKE -> {
            return pick(r, "Why did the zombie stay home? It was feeling rotten!", "What do you call a sleeping villager? A hmm-ock!",
               "Why don't creepers have friends? They always blow up at people!", "How do you trade with a nitwit? Very carefully.",
               "What's a skeleton's favourite instrument? The trom-bone!", "I'd tell you a joke about emeralds, but you couldn't afford it.");
         }
         case FOOD -> {
            return job.equals("farmer") || job.equals("butcher") || job.equals("fisherman") ? "Hungry? I might have something to trade you!"
               : "The farmer sells bread, if you're hungry.";
         }
         case FEEL_GOOD -> {
            return pick(r, "Glad to hear it!", "Wonderful!", "That's good.");
         }
         case FEEL_BAD -> {
            return pick(r, "Oh no... I'm sorry.", "Chin up. Tomorrow's a new day.", "Do you want to talk about it?", "There, there.");
         }
         case YES, NO -> {
            return pick(r, "Alright.", "Mm-hm.", "I see.");
         }
         default -> {
            if (greets) {
               s.awaiting = "how_back";
               return regard > 0.0F ? pick(r, "Hello, " + player + "! Good to see you.", "Hey, " + player + "! How are you?", "Oh, " + player + "! Welcome!")
                  : regard < 0.0F ? pick(r, "Oh. It's you.", "What do you want?") : pick(r, "Hello! I'm " + name + ". Welcome to our village.",
                     "Hi there, traveller.", "Oh! Hello.");
            }

            String own = Ramble.loose(v, player, p.getUUID(), norm, r);
            return own != null ? own : pick(r, "Hmm?", "I'm not sure what you mean.", "Hrm. Interesting.", "You talk funny, traveller.", "Is that so?", "Huh.");
         }
      }
   }

   /** An answer to a question it asked (null: what was said is not an answer to it). */
   static @Nullable String replyTo(String asked, Intents intent, Villager v, ServerPlayer p, RandomSource r, Session s) {
      switch (asked) {
         case "how_back" -> {
            if (intent == Intents.FEEL_GOOD || intent == Intents.YES) {
               return pick(r, "Glad to hear it!", "Good, good.", "That's what I like to hear!");
            }

            if (intent == Intents.FEEL_BAD || intent == Intents.NO) {
               return pick(r, "Oh dear. I hope your day gets better.", "Sorry to hear that. Want some bread?", "Hang in there.");
            }
         }
         case "name_back" -> {
            if (intent == Intents.UNKNOWN || intent == Intents.YES) {
               return "Pleased to meet you, " + p.getName().getString() + "!";
            }
         }
         case "trade_offer" -> {
            if (intent == Intents.YES || intent == Intents.TRADE) {
               return "Right-click me and have a look at my wares!";
            }

            if (intent == Intents.NO) {
               return "Suit yourself.";
            }
         }
         default -> {
         }
      }

      return null;
   }

   /** How it is: by its mood, and why if there is a reason. */
   static String how(Villager v, Mood mood, RandomSource r) {
      return switch (mood) {
         case CHEERFUL -> pick(r, "Wonderful, thank you!", "Never better!", "Great! It's a fine day.");
         case CONTENT -> pick(r, "I'm well, thanks.", "Can't complain.", "Not bad at all.");
         case GLUM -> pick(r, "Oh... not so great.", "I've been better.", "A bit down today.");
         case CROSS -> pick(r, "Annoyed, to be honest.", "Don't ask.", "Some people have no manners.");
         case AFRAID -> pick(r, "Scared! Something's out there!", "I'm frightened.");
         case GRIEVING -> pick(r, "Not good. I've lost someone.", "I'm... grieving.");
         case SLEEPY -> pick(r, "Tired. It's late.", "Sleepy... *yawn*");
      };
   }

   /** Why it feels as it does. */
   static String why(Villager v, Mood mood, RandomSource r) {
      Life life = Life.of(v);
      long now = v.level().getGameTime();
      Life.Event e;
      if ((e = life.latest(Life.FRIEND_DIED, 24000L, now)) != null) {
         return "My friend " + e.who() + " is gone. I miss them so much.";
      }

      if ((e = life.latest(Life.SAW_DEATH, 12000L, now)) != null) {
         return "I saw " + e.who() + " die. I can't get it out of my head.";
      }

      if ((e = life.latest(Life.INSULTED, 2400L, now)) != null) {
         return e.who() + " was rude to me.";
      }

      if ((e = life.latest(Life.CROWDED, 2400L, now)) != null) {
         return e.who() + " kept bumping into me!";
      }

      if ((e = life.latest(Life.HURT, 12000L, now)) != null) {
         return e.who() + " hurt me. I won't forget it.";
      }

      if ((e = life.latest(Life.DANGER, 12000L, now)) != null) {
         return "There was a " + e.who() + " earlier. I'm still shaking.";
      }

      if ((e = life.latest(Life.TRADED, 24000L, now)) != null) {
         return "Business is good! " + e.who() + " traded with me.";
      }

      return switch (mood) {
         case CHEERFUL -> "It's just a good day!";
         case GLUM -> v.level().isRaining() ? "It's this rain, I think." : "I don't know. Just one of those days.";
         case SLEEPY -> "It's past my bedtime!";
         default -> "No reason, really.";
      };
   }

   /** What it thinks of the one talking. */
   static String opinionOf(Villager v, ServerPlayer p, @Nullable Representation known, float regard, RandomSource r) {
      if (p.hasEffect(net.minecraft.world.effect.MobEffects.HERO_OF_THE_VILLAGE)) {
         return "You saved us! You'll always be welcome here.";
      }

      if (regard < 0.0F) {
         return pick(r, "Honestly? I don't trust you.", "After what you did? No.", "Keep your distance and we'll get along.");
      }

      float fam = known == null ? 0.0F : known.familiarity();
      return fam > 0.6F ? pick(r, "You're one of my favourite people!", "Of course! We're friends.") : fam > 0.25F
         ? pick(r, "I like you well enough.", "You're alright.", "We're getting to know each other.") : pick(r, "I don't really know you yet.",
            "We've only just met!");
   }

   /** If they ask about someone it knows by name (a neighbour, a player): what it thinks of them. */
   static @Nullable String aboutSomeone(Villager v, String norm, ServerPlayer asker) {
      long now = v.level().getGameTime();
      for (Life.Event e : Life.of(v).events()) {
         if ((e.type().equals(Life.FRIEND_DIED) || e.type().equals(Life.SAW_DEATH)) && !e.who().isEmpty() && Intents.has(norm, Intents.norm(e.who()).trim())) {
            return e.type().equals(Life.FRIEND_DIED) ? e.who() + "? ...They were my friend. They're gone now." : e.who() + "... I saw it happen. Terrible.";
         }
      }

      for (Representation r : People.mind(v).knowledge().all()) {
         String n = r.name();
         if (n.isEmpty() || r.id().equals(v.getUUID()) || r.id().equals(asker.getUUID()) || !Intents.has(norm, Intents.norm(n).trim())) {
            continue;
         }

         if (r.isPlayer()) {
            float bad = Math.max(r.alarm(), r.anger());
            return bad > 0.25F ? n + "? Stay away from that one." : r.familiarity() > 0.4F ? n + "? Good sort. Always fair with me."
               : r.familiarity() > 0.1F ? n + "? I've seen them around." : n + "? Hardly know them.";
         }

         if (r.kin()) {
            float f = r.familiarity();
            return f > 0.6F ? n + "? We're the best of friends!" : f > 0.3F ? n + "? A good friend of mine." : f > 0.05F ? n + "? A neighbour. Nice enough."
               : n + "? I don't know them well.";
         }
      }

      return null;
   }

   /** Its friends. */
   static String friends(Villager v, FaunaMind mind, RandomSource r) {
      List<String> close = new ArrayList<>();
      for (Representation k : mind.knowledge().all()) {
         if (k.kin() && !k.name().isEmpty() && k.familiarity() > 0.3F) {
            close.add(k.name());
         }
      }

      Life.Event lost = Life.of(v).latest(Life.FRIEND_DIED, 48000L, v.level().getGameTime());
      if (close.isEmpty()) {
         return lost != null ? "I had a friend... " + lost.who() + ". Not anymore." : mind.trait(Trait.SYMPATHY) > 0.6F
            ? "I'm still making friends here." : "I keep to myself, mostly.";
      }

      return close.size() == 1 ? close.get(0) + " is my good friend." : String.join(", ", close.subList(0, Math.min(3, close.size() - 1))) + " and "
         + close.get(Math.min(3, close.size() - 1)) + "... they're my friends.";
   }

   /** What it has heard lately. */
   static String news(Villager v, FaunaMind mind, RandomSource r, long now) {
      Life life = Life.of(v);
      Life.Event e;
      if ((e = life.latest(Life.FRIEND_DIED, 24000L, now)) != null || (e = life.latest(Life.SAW_DEATH, 24000L, now)) != null) {
         return "Have you heard? " + e.who() + " died. Terrible business.";
      }

      if ((e = life.latest(Life.DANGER, 24000L, now)) != null) {
         return "There was a " + e.who() + " in the village! I barely got away.";
      }

      // what the world has done about here lately (the World Engine): a falling star, a raid, a herd passing...
      String world = com.wildminds.world.WorldMinds.news((ServerLevel)v.level(), v.blockPosition());
      if (world != null) {
         return world;
      }

      for (Representation k : mind.knowledge().all()) {
         if (k.isPlayer() && !k.name().isEmpty() && Math.max(k.alarm(), k.anger()) > 0.25F) {
            return "Word is " + k.name() + " is trouble. Be careful around them.";
         }
      }

      if ((e = life.latest(Life.TRADED, 24000L, now)) != null) {
         return e.who() + " came by to trade. Business is good!";
      }

      return pick(r, "Nothing much happens around here.", "Quiet as ever.", "The crops are coming along nicely. That's about it.");
   }

   /** Where a place it knows (home, the bell, its work) is from here; it looks that way. */
   static String place(Villager v, ServerPlayer p, MemoryModuleType<GlobalPos> memory, String lead, String none, RandomSource r) {
      var at = v.getBrain().getMemory(memory);
      if (at.isEmpty() || at.get().dimension() != v.level().dimension()) {
         return none;
      }

      BlockPos pos = at.get().pos();
      v.getBrain().setMemoryWithExpiry(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos), 40L);
      double dx = pos.getX() + 0.5 - v.getX();
      double dz = pos.getZ() + 0.5 - v.getZ();
      int d = (int)Math.round(Math.sqrt(dx * dx + dz * dz));
      if (d < 3) {
         return lead + "right here!";
      }

      return lead + d + " blocks " + compass(dx, dz) + " of here." + (memory == MemoryModuleType.HOME ? pick(r, " Cosy little place.", "", " Don't let yourself in!")
         : "");
   }

   /** The way (dx, dz) points: north, north-east... */
   static String compass(double dx, double dz) {
      double deg = (Math.toDegrees(Math.atan2(dx, -dz)) + 360.0) % 360.0;
      String[] ways = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
      return ways[(int)Math.round(deg / 45.0) % 8];
   }

   static String jobTalk(String job, RandomSource r) {
      return switch (job) {
         case "farmer" -> "I'm a farmer. Wheat, carrots, potatoes... I grow the food around here. Want to trade?";
         case "librarian" -> "I'm the librarian. Books, enchantments, knowledge! Interested?";
         case "cleric" -> "I'm a cleric. Potions, redstone, and a bit of wisdom. Need anything?";
         case "armorer" -> "Armourer, at your service. I'll keep you in one piece. Want a look?";
         case "weaponsmith" -> "I make weapons. Swords and axes, the sharpest around. Want to see?";
         case "toolsmith" -> "Toolsmith. A good pickaxe makes all the difference. Need one?";
         case "butcher" -> "I'm the butcher. Fresh meat, cooked to perfection. Hungry?";
         case "fisherman" -> "I fish! The river's full of them. Want some?";
         case "fletcher" -> "Fletcher. Bows and arrows. Want to trade?";
         case "leatherworker" -> "Leatherworker. Tunics, saddles... fine work. Interested?";
         case "mason" -> "I'm a mason. Stone, bricks, everything sturdy. Want some?";
         case "cartographer" -> "Cartographer! I make maps. Some lead to treasure... Want one?";
         case "shepherd" -> "Shepherd. Wool in every colour. Want some?";
         case "baker" -> "I'm the baker! Bread, cookies, cakes, all fresh from my oven. Hungry?";
         case "carpenter" -> "Carpenter. Chests, doors, ladders, barrels... if it's wood, I make it. Need something built?";
         case "beekeeper" -> "I keep the bees. Honey, honeycomb, candles. Don't worry, they're friendly. Mostly.";
         case "miner" -> "Miner. I wash gravel at my sluice for iron, coal, stone, gold... and I bring it round to the smiths. Even a diamond, now and then.";
         case "lumberjack" -> "Lumberjack! I fell the trees round here, plant new ones, and keep the carpenter and the rest in wood.";
         case "nitwit" -> "Me? I, uh... I look at things. Mostly rocks.";
         default -> "I don't have a trade yet. I'm still looking for a workstation.";
      };
   }

   static String kid(Villager v, RandomSource r, Intents intent, boolean greets, String player) {
      if (intent == Intents.NAME) {
         return "I'm " + Names.of(v) + "! I'm this many years old!";
      }

      if (intent == Intents.JOKE) {
         return "Knock knock! ...I forgot the rest. Hehe!";
      }

      if (intent == Intents.INSULT) {
         return "That's mean! I'm telling!";
      }

      return greets ? pick(r, "Hi " + player + "! Wanna play tag?", "Hello! You're tall!", "Hiii!") : pick(r, "Hehe!", "Tag! You're it!", "I'm not allowed to talk to strangers.",
         "Can you build me a treehouse?", "Wanna see me run really fast?");
   }
}

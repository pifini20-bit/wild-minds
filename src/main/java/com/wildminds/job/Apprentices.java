package com.wildminds.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.mixin.VillagerAccessor;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Names;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.schedule.Activity;
import org.jspecify.annotations.Nullable;

/**
 * Apprentices. By day a village's children follow its workers about and watch them at work, asking about it now and
 * then, and are shown how ("Watch: now for quenching the blade."); what they learn of each trade is saved with them.
 * A child grown up who takes up a trade it watched long enough starts the better for it: it knows what an apprentice
 * knows, and rises to one straight away (the game's own way); having watched a long while, it knows what a journeyman
 * knows too, and is one the day after (a level a day: {@link Practice}). And a villager working near a better hand of its
 * own trade (an expert or a master, above it) learns from them as they work: its work teaches it half as much again, and
 * it gets a lesson now and then besides.
 */
public final class Apprentices {
   /** What a child has learned of each trade (ticks of watching, by profession), and who taught it most of each. */
   public record Learned(Map<String, Integer> ticks, Map<String, String> teachers) {
      public static final Codec<Learned> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("ticks", Map.of()).forGetter(Learned::ticks),
         Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("teachers", Map.of()).forGetter(Learned::teachers)
      ).apply(i, Learned::new));
   }

   public static final AttachmentType<Learned> LEARNED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "learned"),
      b -> b.persistent(Learned.CODEC));
   /** Watching enough for an apprentice's start, and for a journeyman's (ticks). */
   public static final int APPRENTICE = 2400;
   public static final int JOURNEYMAN = 9600;
   /** How near a child must be to watch, and how far it looks for someone to watch. */
   static final double WATCH = 4.0;
   static final double LOOK = 24.0;
   static final int EVERY = 20;
   /** Whom each child is watching; each novice learning from; how long each novice has worked by a master. */
   private static final Map<Villager, Villager> MENTOR = new WeakHashMap<>();
   private static final Map<Villager, Villager> MASTER = new WeakHashMap<>();
   private static final Map<Villager, Integer> TAUGHT = new WeakHashMap<>();

   private Apprentices() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(LEARNED);
   }

   public static boolean on() {
      return Config.get.jobs.apprentices && Workshop.on();
   }

   /** Once a second: the children watching, the grown-up taking up what they learned, the others learning from better hands. */
   public static void tick(MinecraftServer server) {
      if (!on() || server.getTickCount() % EVERY != 0) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         for (Villager v : level.getEntities(com.wildminds.folk.Folk.WILD_FOLK, Villager::isAlive)) {
            if (v.isBaby()) {
               watch(level, v);
            } else {
               if (v.hasAttached(LEARNED)) {
                  grownUp(level, v);
               }

               fromMaster(level, v);
            }
         }
      }
   }

   static boolean day(ServerLevel level) {
      long t = level.getOverworldClockTime() % 24000L;
      return t >= 1000L && t < 11500L;
   }

   /** A child, by day: watches a worker at work (finding one first), learning its trade. */
   static void watch(ServerLevel level, Villager child) {
      var brain = child.getBrain();
      if (!day(level) || child.isSleeping() || brain.isActive(Activity.PANIC) || brain.isActive(Activity.RAID) || brain.isActive(Activity.HIDE)) {
         MENTOR.remove(child);
         return;
      }

      Villager mentor = MENTOR.get(child);
      if (mentor == null || !mentor.isAlive() || mentor.distanceTo(child) > LOOK || !working(mentor)) {
         mentor = null;
         double best = LOOK * LOOK;
         // (on its own level: one it could walk to)
         for (Villager o : com.wildminds.folk.Folk.near(level, child.getBoundingBox().inflate(LOOK, 3.0, LOOK), o -> !o.isBaby()
            && Math.abs(o.getY() - child.getY()) <= 3.0 && working(o))) {
            double d = o.distanceToSqr(child);
            if (d < best) {
               best = d;
               mentor = o;
            }
         }

         if (mentor == null) {
            MENTOR.remove(child);
            return;
         }

         MENTOR.put(child, mentor);
      }

      brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(mentor, true));
      double d = mentor.distanceTo(child);
      if (d > WATCH - 1.0) {
         brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(mentor, false), 0.5F, 2));
      }

      if (d > WATCH) {
         return;
      }

      String trade = profession(mentor);
      if (trade == null) {
         return;
      }

      Learned l = child.getAttachedOrElse(LEARNED, new Learned(Map.of(), Map.of()));
      Map<String, Integer> ticks = new HashMap<>(l.ticks());
      Map<String, String> teachers = new HashMap<>(l.teachers());
      ticks.merge(trade, EVERY, Integer::sum);
      teachers.putIfAbsent(trade, Names.of(mentor));
      child.setAttached(LEARNED, new Learned(ticks, teachers));
      // now and then, a word about the work
      RandomSource r = child.getRandom();
      if (r.nextInt(25) == 0 && !Speech.spokeWithin(mentor, 200) && !Speech.spokeWithin(child, 200)) {
         Products.Trade t = Products.of(mentor);
         Work w = Work.of(mentor);
         Products.Product p = t == null || w.making == null ? null : Products.product(t, w.making);
         String step = p == null ? null : Workshop.stepsOf(t, p).get(Math.max(0, Workshop.stage(mentor, t, p))).doing();
         if (r.nextBoolean()) {
            Speech.say(child, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(r, "What's that for?", "Can I try?", "Why do you do it like that?",
               "How did you learn that?", "When I'm big I'll do that too!")), 60);
         } else {
            String name = Names.of(child);
            Speech.say(mentor, Net.SPEECH, Component.literal(step != null ? Workshop.ChatLines.pick(r, "Watch, " + name + ": now for " + step + ".",
               "See? " + Workshop.cap(step) + ". Gently does it.", "This is " + step + ", " + name + ". Mind the sparks.")
               : Workshop.ChatLines.pick(r, "Stay close and watch, " + name + ".", "One day this'll be yours to do.")), 60);
         }
      }
   }

   /** Whether {@code v} is at its trade's work just now (worth watching). */
   static boolean working(Villager v) {
      return Products.of(v) != null && Workshop.atBench(v);
   }

   static @Nullable String profession(Villager v) {
      return v.getVillagerData().profession().unwrapKey().map(k -> k.identifier().toString()).orElse(null);
   }

   /** A grown child, taken up a trade: what it watched of it gives it a start (an apprentice's, or a journeyman's). */
   static void grownUp(ServerLevel level, Villager v) {
      String trade = profession(v);
      if (trade == null || Products.of(v) == null) {
         return;
      }

      Learned l = v.getAttached(LEARNED);
      v.removeAttached(LEARNED);
      int watched = l == null ? 0 : l.ticks().getOrDefault(trade, 0);
      if (watched < APPRENTICE || v.getVillagerData().level() > 1) {
         return;
      }

      // what it watched, a head start: enough to be an apprentice (it rises straight away, the game's own way), or, having
      // watched long, as much as a journeyman knows (and it is one tomorrow, a level a day)
      int to = watched >= JOURNEYMAN ? 3 : 2;
      Practice.learn(level, v, Math.max(0, VillagerData.getMinXpPerLevel(to) - v.getVillagerXp()));
      String teacher = l.teachers().getOrDefault(trade, "the others");
      Speech.force(v, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(v.getRandom(), "I watched " + teacher + " at this when I was small. I know a thing or two!",
         "All those days watching " + teacher + " at work... I know how it's done.")), 80, 0);
      level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + v.getBbHeight() + 0.2, v.getZ(), 8, 0.4, 0.3, 0.4,
         0.0);
   }

   /**
    * A villager at work near a better hand of its own trade (an expert or master, above it), also at work: it learns from
    * them as it works (all it does teaches it half as much again, and a lesson now and then besides).
    */
   static void fromMaster(ServerLevel level, Villager v) {
      int lvl = v.getVillagerData().level();
      if (lvl >= 5 || !working(v)) {
         MASTER.remove(v);
         return;
      }

      String trade = profession(v);
      Villager master = MASTER.get(v);
      if (master == null || !master.isAlive() || master.distanceTo(v) > 16.0 || !working(master) || master.getVillagerData().level() <= lvl) {
         master = null;
         List<Villager> near = com.wildminds.folk.Folk.near(level, v.getBoundingBox().inflate(16.0, 3.0, 16.0), o -> o != v && !o.isBaby()
            && Math.abs(o.getY() - v.getY()) <= 3.0 && o.getVillagerData().level() >= 4 && o.getVillagerData().level() > lvl && trade != null
            && trade.equals(profession(o)) && working(o));
         if (!near.isEmpty()) {
            master = near.getFirst();
         }
      }

      if (master == null) {
         MASTER.remove(v);
         return;
      }

      MASTER.put(v, master);
      // (a little experience every few seconds of working side by side)
      int t = TAUGHT.merge(v, EVERY, Integer::sum);
      if (t % 100 != 0) {
         return;
      }

      // (a lesson: shown how, by a better hand)
      int before = v.getVillagerData().level();
      Practice.did(level, v, null, 0.6F, null);
      if (v.getVillagerData().level() > before || ((VillagerAccessor)v).wildminds$getRising()) {
         if (!Speech.spokeWithin(master, 200)) {
            Speech.say(master, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(v.getRandom(), "Well done, " + Names.of(v)
               + ". You've the hang of it now.", "You're learning fast, " + Names.of(v) + ".")), 70);
         }
      } else if (v.getRandom().nextInt(6) == 0 && !Speech.spokeWithin(master, 200)) {
         Speech.say(master, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(v.getRandom(), "Not like that, " + Names.of(v) + ". Like this.",
            "Keep the iron hot, " + Names.of(v) + ".", "Good. Again, slower.", "Watch my hands, " + Names.of(v) + ".")), 60);
      }
   }

   /** What a child is about, watching ("Watching Hester at work"), or a novice learning ("Learning from Hester"); null if neither. */
   public static @Nullable String doing(Villager v) {
      Villager m = v.isBaby() ? MENTOR.get(v) : MASTER.get(v);
      if (m == null || !m.isAlive()) {
         return null;
      }

      return v.isBaby() ? "Watching " + Names.of(m) + " at work" : null;
   }

   /** Whom {@code v} learns from just now (a child's worker, a novice's master), or null. */
   public static @Nullable Villager mentor(Villager v) {
      return v.isBaby() ? MENTOR.get(v) : MASTER.get(v);
   }

   /** How long {@code child} has watched {@code trade} ("minecraft:weaponsmith"), in ticks. */
   public static int watched(Villager child, String trade) {
      Learned l = child.getAttached(LEARNED);
      return l == null ? 0 : l.ticks().getOrDefault(trade, 0);
   }
}

package com.wildminds.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.mixin.VillagerAccessor;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Life;
import com.wildminds.villager.Names;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.schedule.Activity;
import org.jspecify.annotations.Nullable;

/**
 * Learning by doing. A villager gets better at its trade by working at it, not only by trading with players:
 * <ul>
 * <li>Each thing it makes (for its shelf, an order, its chest), each haul, tree felled, vein dug or house built teaches
 * it a little: more for harder work, more the first few times it makes a thing than the hundredth, more for a piece that
 * came out well (and a little from a botched one), more working beside a better hand of its own trade.</li>
 * <li>Each villager has its own knack for learning (from its own id, so always the same): a natural learns a third
 * faster, a slow one a third slower.</li>
 * <li>The higher it is, the slower it goes: a novice learns its trade in a day or so of steady work, a master is years in
 * the making (weeks of play).</li>
 * <li>It rises the game's own way (its trades grow, and it glows a moment), at most a level a day by its own work: the
 * rest keeps for tomorrow. It says so, its neighbours are glad for it, and it remembers when.</li>
 * </ul>
 * Trading with players still counts as it always has (and is not held to a level a day).
 */
public final class Practice {
   /** What a villager has made (each thing, how often), its learning not yet a whole point, and the day it last rose. */
   public record Learning(Map<String, Integer> made, float carry, long rose) {
      public static final Learning NONE = new Learning(Map.of(), 0.0F, Long.MIN_VALUE);
      public static final Codec<Learning> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("made", Map.of()).forGetter(Learning::made),
         Codec.FLOAT.optionalFieldOf("carry", 0.0F).forGetter(Learning::carry),
         Codec.LONG.optionalFieldOf("rose", Long.MIN_VALUE).forGetter(Learning::rose)
      ).apply(i, Learning::new));
   }

   public static final AttachmentType<Learning> LEARNING = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "practice"),
      b -> b.persistent(Learning.CODEC));
   static final String[] RANKS = {"novice", "apprentice", "journeyman", "expert", "master"};

   private Practice() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(LEARNING);
   }

   public static boolean on() {
      return Config.get.jobs.practice && Config.get.people();
   }

   static Learning of(Villager v) {
      Learning l = v.getAttached(LEARNING);
      return l == null ? Learning.NONE : l;
   }

   /** The day it is, for "a level a day" (by the world's own count of ticks: it goes on with the daylight cycle stopped). */
   static long day(ServerLevel level) {
      return level.getGameTime() / 24000L;
   }

   /** {@code v}'s knack for learning: 0.7 (slow) to 1.35 (a natural), the same always. */
   public static float knack(Villager v) {
      long bits = v.getUUID().getMostSignificantBits() ^ (v.getUUID().getLeastSignificantBits() * 31L);
      return 0.7F + 0.65F * (float)((bits >>> 11) % 1000L) / 1000.0F;
   }

   /** How hard learning comes at each level (a master has nothing more to learn of it). */
   static float hardness(int level) {
      return switch (level) {
         case 1 -> 1.0F;
         case 2 -> 0.8F;
         case 3 -> 0.55F;
         case 4 -> 0.35F;
         default -> 0.0F;
      };
   }

   /** What making {@code p} teaches, before the rest: harder things, and longer ones, more. */
   static float worth(Products.Product p) {
      return 0.8F + p.level() * 0.45F + Math.min(1.0F, p.ticks() / 1200.0F);
   }

   /**
    * {@code v} did a piece of work ({@code what}, a product's key, or null for work of no one thing), worth {@code base}
    * before its knack, the newness of it, its level, a teacher beside it and how well it came out ({@code q}, if known).
    */
   public static void did(ServerLevel level, Villager v, @Nullable String what, float base, @Nullable Quality q) {
      if (!on() || v.isBaby() || Products.of(v) == null) {
         return;
      }

      Learning l = of(v);
      int n = what == null ? 0 : l.made().getOrDefault(what, 0);
      // (new work teaches most: the first time more than ever after; the hundredth time, half what it did)
      float newness = what == null ? 1.0F : Math.max(0.5F, 1.0F / (1.0F + n / 12.0F)) * (n == 0 ? 1.5F : 1.0F);
      float teacher = Apprentices.mentor(v) != null ? 1.5F : 1.0F;
      float made = q == null ? 1.0F : switch (q) {
         // (a botched piece teaches something too)
         case CRUDE -> 0.8F;
         case FINE -> 1.1F;
         case SUPERIOR -> 1.25F;
         case MASTERWORK -> 1.5F;
         case LEGENDARY -> 1.75F;
         case MYTHIC -> 2.0F;
         case EXISTENCE -> 2.5F;
         default -> 1.0F;
      };
      float gained = base * newness * teacher * made * knack(v) * hardness(v.getVillagerData().level()) * (float)Config.get.jobs.learning;
      Map<String, Integer> counts = l.made();
      if (what != null) {
         counts = new HashMap<>(l.made());
         counts.merge(what, 1, Integer::sum);
      }

      float carry = l.carry() + gained;
      int whole = (int)carry;
      v.setAttached(LEARNING, new Learning(counts, carry - whole, l.rose()));
      if (whole > 0) {
         learn(level, v, whole);
      }
   }

   /** {@code v} learned {@code xp} by its own work (or a sale): towards its next level, which it rises to if it may today. */
   public static void learn(ServerLevel level, Villager v, int xp) {
      if (xp <= 0 || v.isBaby()) {
         return;
      }

      v.setVillagerXp(v.getVillagerXp() + xp);
      if (on()) {
         check(level, v);
      }
   }

   /** Whether {@code v} has learned enough for its next level, and may rise today: if so, it rises (the game's own way). */
   static void check(ServerLevel level, Villager v) {
      int lvl = v.getVillagerData().level();
      if (!VillagerData.canLevelUp(lvl) || v.getVillagerXp() < VillagerData.getMaxXpPerLevel(lvl) || v.isTrading() || v.isSleeping()
         || v.getBrain().isActive(Activity.PANIC) || v.getVillagerData().profession().is(VillagerProfession.NONE)) {
         return;
      }

      VillagerAccessor a = (VillagerAccessor)v;
      if (a.wildminds$getRising()) {
         return;
      }

      Learning l = of(v);
      long today = day(level);
      if (l.rose() == today) {
         // (it rose today already: the rest keeps for tomorrow)
         return;
      }

      v.setAttached(LEARNING, new Learning(l.made(), l.carry(), today));
      // the game's own rise: in a moment, its new trades, and it glows
      a.wildminds$setMerchantTimer(40);
      a.wildminds$setRising(true);
      String rank = RANKS[Math.min(4, lvl)];
      String trade = Workshop.job(v).getString().toLowerCase(java.util.Locale.ROOT);
      Life.of(v).note(Life.ROSE, rank, level.getGameTime());
      RandomSource r = v.getRandom();
      String line = pick(r, "I've got the knack of it now! " + cap(Products.article(rank)) + " " + rank + " " + trade + ", me!",
         "All that work paid off. I'm " + Products.article(rank) + " " + rank + " now!",
         "Did you see that? I've really got the hang of this.");
      Speech.force(v, Net.SPEECH, Component.literal(line), 90, 0);
      Component chat = Component.literal(Names.of(v)).withStyle(ChatFormatting.GOLD).append(Component.literal(" is " + Products.article(rank) + " " + rank
         + " " + trade + " now.").withStyle(ChatFormatting.GRAY));
      for (ServerPlayer p : level.players()) {
         if (p.distanceTo(v) < 24.0 && Config.get.villagers.chatLines) {
            p.sendSystemMessage(chat);
         }
      }

      // a neighbour glad for it
      for (Villager o : com.wildminds.folk.Folk.near(level, v.getBoundingBox().inflate(10.0, 3.0, 10.0), o -> o != v && o.isAlive()
         && !o.isSleeping())) {
         if (!Speech.spokeWithin(o, 100)) {
            Speech.say(o, Net.SPEECH, Component.literal(o.isBaby() ? pick(r, "Yay, " + Names.of(v) + "!", "Wow!") : pick(r, "Well done, " + Names.of(v)
               + "!", "Knew you had it in you.", "About time, " + Names.of(v) + "!")), 60);
            break;
         }
      }
   }

   /** Every ten seconds: those who learned enough yesterday (or by a sale, or a lesson) and may rise today, rise. */
   public static void tick(MinecraftServer server) {
      if (!on() || server.getTickCount() % 200 != 0) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         for (Villager v : level.getEntities(com.wildminds.folk.Folk.WILD_FOLK, Villager::isAlive)) {
            if (!v.isBaby() && v.getVillagerData().level() < 5) {
               check(level, v);
            }
         }
      }
   }

   /** How {@code v} is getting on ("a journeyman, a good way to expert; a natural"), for the ledger; "" if it has no trade. */
   public static String said(Villager v) {
      if (Products.of(v) == null || v.isBaby()) {
         return "";
      }

      int lvl = v.getVillagerData().level();
      String rank = RANKS[Math.max(0, Math.min(4, lvl - 1))];
      String out = rank;
      if (VillagerData.canLevelUp(lvl)) {
         int from = VillagerData.getMinXpPerLevel(lvl);
         int to = VillagerData.getMaxXpPerLevel(lvl);
         float done = Math.max(0.0F, Math.min(1.0F, (v.getVillagerXp() - from) / (float)Math.max(1, to - from)));
         String next = RANKS[Math.min(4, lvl)];
         out += done >= 1.0F ? ", ready to be " + Products.article(next) + " " + next : done >= 0.66F ? ", nearly " + Products.article(next) + " " + next
            : done >= 0.33F ? ", a good way to " + next : ", learning";
      }

      float k = knack(v);
      return out + (k >= 1.2F ? "; a natural" : k <= 0.85F ? "; slow to learn" : "");
   }

   /** For its persona: how it is getting on at its trade. */
   public static String persona(Villager v) {
      String s = said(v);
      if (s.isEmpty()) {
         return "";
      }

      float k = knack(v);
      return "At your trade you are " + Products.article(s) + " " + s + (k >= 1.2F ? " (it comes easily to you)" : k <= 0.85F ? " (it comes slowly to you)" : "")
         + ". You get better by working at it.";
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }

   static String cap(String s) {
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }
}

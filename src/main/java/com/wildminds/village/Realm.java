package com.wildminds.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.liveengine.Seeds;
import com.wildminds.job.Products;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import org.jspecify.annotations.Nullable;

/**
 * Settlements and kingdoms. Every village (found by its bell; the bells of one town, as a big town has several, are one
 * settlement) has a name of its own, given when it is first found, and belongs to one of five kingdoms by the land it
 * stands in: Aldermere of the plains, Thornwald of the pine forests, Whitecrest of the snows, Sunreach of the deserts, and
 * Ambervale of the savannas. A player coming into a settlement sees its name and kingdom; villagers know where they live
 * ("I'm Hester, of Oakhollow, in Aldermere") and say so, and the language model knows it. Settlements are saved with the
 * world. ({@link Crown}: each kingdom's capital, its Sovereign and court.)
 */
public final class Realm {
   /** A kingdom: its key, its name, what it is called in full, and the pieces its settlements' names are made of. */
   public enum Kingdom {
      ALDERMERE("aldermere", "Aldermere", ChatFormatting.GOLD, new String[] {"Oak", "Mill", "Brook", "Mead", "Hay", "Ash", "Elm", "Barley", "Wil", "Lark"},
         new String[] {"hollow", "ford", "stead", "field", "bury", "wick", "dale", "mere", "ton", "well"}),
      THORNWALD("thornwald", "Thornwald", ChatFormatting.DARK_GREEN, new String[] {"Pine", "Fir", "Wolf", "Thorn", "Moss", "Raven", "Bear", "Spruce",
         "Hollin", "Cedar"}, new String[] {"wald", "holt", "gard", "shaw", "rest", "hold", "fell", "wood", "brook", "watch"}),
      WHITECREST("whitecrest", "Whitecrest", ChatFormatting.AQUA, new String[] {"Frost", "Snow", "White", "Ice", "Rime", "Winter", "Cold", "Glen",
         "Silver", "Hoar"}, new String[] {"crest", "peak", "fold", "haven", "hearth", "drift", "moor", "reach", "vale", "gate"}),
      SUNREACH("sunreach", "Sunreach", ChatFormatting.YELLOW, new String[] {"Sand", "Sun", "Dune", "Ember", "Gold", "Amber", "Salt", "Palm", "Mirage",
         "Copper"}, new String[] {"well", "spring", "rest", "gate", "stone", "haven", "reach", "court", "oasis", "rock"}),
      AMBERVALE("ambervale", "Ambervale", ChatFormatting.GOLD, new String[] {"Amber", "Red", "Dust", "Acacia", "Long", "Lion", "Ochre", "Tall", "Dry",
         "Grass"}, new String[] {"vale", "plain", "stead", "ridge", "run", "field", "shade", "hill", "cross", "camp"});

      public final String key;
      public final String said;
      public final ChatFormatting colour;
      final String[] heads;
      final String[] tails;

      Kingdom(String key, String said, ChatFormatting colour, String[] heads, String[] tails) {
         this.key = key;
         this.said = said;
         this.colour = colour;
         this.heads = heads;
         this.tails = tails;
      }

      /** "the Kingdom of Aldermere". */
      public String full() {
         return "the Kingdom of " + this.said;
      }

      public static Kingdom of(String key) {
         for (Kingdom k : values()) {
            if (k.key.equals(key)) {
               return k;
            }
         }

         return ALDERMERE;
      }
   }

   /** A settlement: its id, its bell (the first found), name, kingdom, and the day it was found. */
   public record Settlement(UUID id, BlockPos bell, String name, String kingdom, long founded, String rank) {
      static final Codec<Settlement> CODEC = RecordCodecBuilder.create(i -> i.group(
         UUIDUtil.CODEC.fieldOf("id").forGetter(Settlement::id),
         BlockPos.CODEC.fieldOf("bell").forGetter(Settlement::bell),
         Codec.STRING.fieldOf("name").forGetter(Settlement::name),
         Codec.STRING.fieldOf("kingdom").forGetter(Settlement::kingdom),
         Codec.LONG.optionalFieldOf("founded", 0L).forGetter(Settlement::founded),
         Codec.STRING.optionalFieldOf("rank", "").forGetter(Settlement::rank)
      ).apply(i, Settlement::new));

      public Kingdom realm() {
         return Kingdom.of(this.kingdom);
      }

      /** How big it is: "hamlet", "village", "town" or "city" (a village, till it has been counted). */
      public String size() {
         return this.rank.isEmpty() ? "village" : this.rank;
      }

      Settlement withRank(String r) {
         return new Settlement(this.id, this.bell, this.name, this.kingdom, this.founded, r);
      }
   }

   /** How big a settlement is, by how many live there (children too): a hamlet, a village (6), a town (15), a city (30). */
   static final String[] RANKS = {"hamlet", "village", "town", "city"};
   static final int[] FROM = {0, 6, 15, 30};

   /**
    * The size of a settlement of {@code people} that was {@code was}: grown as soon as it reaches the next size; shrunk
    * only once it has two fewer than its own (so a death or a newcomer at the edge does not toss it back and forth).
    */
   public static String rankFor(int people, String was) {
      int now = 0;
      for (int i = 0; i < FROM.length; i++) {
         if (people >= FROM[i]) {
            now = i;
         }
      }

      int before = java.util.Arrays.asList(RANKS).indexOf(was);
      if (before > now && people >= FROM[before] - 2) {
         return was;
      }

      return RANKS[now];
   }

   /** How many live in {@code s}: those who meet at its bells (or, with no meeting place, live about its bell). */
   public static int people(ServerLevel level, Settlement s) {
      BlockPos bell = s.bell();
      int n = 0;
      for (Villager v : level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(bell).inflate(SAME, 32.0, SAME), Villager::isAlive)) {
         BlockPos meet = v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos)
            .orElse(null);
         if (meet != null ? at(level, meet) != null && at(level, meet).id().equals(s.id())
            : Math.abs(v.getX() - bell.getX()) <= 24.0 && Math.abs(v.getZ() - bell.getZ()) <= 24.0 && Math.abs(v.getY() - bell.getY()) <= 4.0) {
            n++;
         }
      }

      return n;
   }

   /** Each loaded settlement counted: its size now; one grown is told of (the bell rung, its people cheering). */
   public static void grow(ServerLevel level) {
      List<Settlement> all = new ArrayList<>(settlements(level));
      boolean changed = false;
      for (int i = 0; i < all.size(); i++) {
         Settlement s = all.get(i);
         if (!live(level, s.bell())) {
            continue;
         }

         String r = rankFor(people(level, s), s.rank());
         // (the pyramid: it rises no further than what is beneath it bears)
         int ri = java.util.Arrays.asList(RANKS).indexOf(r);
         int si = java.util.Arrays.asList(RANKS).indexOf(s.rank());
         String held = null;
         while (ri > Math.max(si, 0)) {
            String lacks = Pyramid.lacks(level, s, RANKS[ri], all);
            if (lacks == null) {
               break;
            }

            held = held == null ? RANKS[ri] + ": " + lacks : held;
            ri--;
         }

         r = RANKS[Math.max(ri, 0)];
         if (held != null) {
            HELD_BACK.put(s.id(), held);
         } else {
            HELD_BACK.remove(s.id());
         }

         if (r.equals(s.rank())) {
            continue;
         }

         boolean grew = !s.rank().isEmpty() && java.util.Arrays.asList(RANKS).indexOf(r) > java.util.Arrays.asList(RANKS).indexOf(s.rank());
         all.set(i, s.withRank(r));
         changed = true;
         if (grew) {
            grew(level, all.get(i));
         }
      }

      if (changed) {
         save(level, all, saved(level).courts());
      }
   }

   /**
    * Whether the settlement about {@code bell} is all there just now: its villagers loaded and about, not only its blocks
    * (a player gone some way off leaves the blocks loaded a while after the villagers are put away; counted then, a town
    * would seem empty).
    */
   public static boolean live(ServerLevel level, BlockPos bell) {
      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if (!level.isPositionEntityTicking(bell.offset(dx * 16, 0, dz * 16))) {
               return false;
            }
         }
      }

      return true;
   }

   /** Tests: a settlement of {@code k} founded at {@code bell}, whatever the land (another bell of a settlement near is of it). */
   public static Settlement foundAs(ServerLevel level, BlockPos bell, Kingdom k) {
      Settlement s = found(level, bell);
      if (s.realm() == k) {
         return s;
      }

      Settlement as = new Settlement(s.id(), s.bell(), s.name(), k.key, s.founded(), s.rank());
      List<Settlement> all = new ArrayList<>(settlements(level));
      all.replaceAll(o -> o.id().equals(s.id()) ? as : o);
      save(level, all, saved(level).courts());
      return as;
   }

   /** Tests: every settlement and court of the world forgotten (the test world is kept from one run to the next). */
   public static void forgetAll(ServerLevel level) {
      save(level, List.of(), List.of());
      IN.clear();
   }

   /** Tests: the settlement {@code id} forgotten. */
   public static void unfound(ServerLevel level, UUID id) {
      List<Settlement> all = new ArrayList<>(settlements(level));
      all.removeIf(o -> o.id().equals(id));
      save(level, all, saved(level).courts());
   }

   /** Tests: {@code id}'s size set to {@code rank} (as if counted so). */
   public static void rank(ServerLevel level, UUID id, String rank) {
      List<Settlement> all = new ArrayList<>(settlements(level));
      all.replaceAll(s -> s.id().equals(id) ? s.withRank(rank) : s);
      save(level, all, saved(level).courts());
   }

   /** What holds each settlement back from rising, by the realm's pyramid ("town: settlements of its kingdom about it"). */
   public static final Map<UUID, String> HELD_BACK = new java.util.concurrent.ConcurrentHashMap<>();

   /** Settlements that have grown (tests): by id, into what. */
   public static final Map<UUID, String> GREW = new HashMap<>();

   /** {@code s} has grown: everyone near is told, the bell rings, and its people cheer. */
   static void grew(ServerLevel level, Settlement s) {
      GREW.put(s.id(), s.rank());
      Component news = Component.literal(s.name() + " has grown into " + Products.article(s.rank()) + " " + s.rank() + "!").withStyle(s.realm().colour);
      for (ServerPlayer p : level.players()) {
         if (p.blockPosition().closerThan(s.bell(), 128.0)) {
            p.sendSystemMessage(news);
         }
      }

      level.playSound(null, s.bell(), net.minecraft.sounds.SoundEvents.BELL_BLOCK, net.minecraft.sounds.SoundSource.BLOCKS, 2.0F, 1.0F);
      level.sendParticles(net.minecraft.core.particles.ParticleTypes.FIREWORK, s.bell().getX() + 0.5, s.bell().getY() + 2.0, s.bell().getZ() + 0.5, 30, 1.0,
         1.0, 1.0, 0.1);
      int cheered = 0;
      for (Villager v : level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(s.bell()).inflate(16.0, 4.0, 16.0), v -> v.isAlive()
         && !v.isSleeping())) {
         com.wildminds.net.Speech.say(v, com.wildminds.net.Net.SPEECH, Component.literal(pick(v.getRandom(), "We're " + Products.article(s.rank()) + " "
            + s.rank() + " now!", "Who'd have thought it? " + cap(Products.article(s.rank())) + " " + s.rank() + "!", "Hooray for " + s.name() + "!")), 70);
         if (++cheered >= 3) {
            break;
         }
      }
   }

   static String cap(String s) {
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }

   /** As saved with the world: its settlements, and each kingdom's court. */
   public record Saved(List<Settlement> settlements, List<Crown.Court> courts) {
      static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Settlement.CODEC.listOf().optionalFieldOf("settlements", List.of()).forGetter(Saved::settlements),
         Crown.Court.CODEC.listOf().optionalFieldOf("courts", List.of()).forGetter(Saved::courts)
      ).apply(i, Saved::new));
   }

   public static final AttachmentType<Saved> REALM = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "realm"),
      b -> b.persistent(Saved.CODEC));
   /** How near another bell must be to be of the same settlement (a big town has several), and how far a settlement reaches. */
   static final double SAME = 96.0;
   static final double REACH = 80.0;
   /** The settlement each player was last in. */
   private static final Map<UUID, UUID> IN = new HashMap<>();

   private Realm() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(REALM);
   }

   public static boolean on() {
      return Config.get.villages.kingdoms;
   }

   public static Saved saved(ServerLevel level) {
      return level.getAttachedOrElse(REALM, new Saved(List.of(), List.of()));
   }

   static void save(ServerLevel level, List<Settlement> settlements, List<Crown.Court> courts) {
      level.setAttached(REALM, new Saved(List.copyOf(settlements), List.copyOf(courts)));
   }

   public static List<Settlement> settlements(ServerLevel level) {
      return saved(level).settlements();
   }

   /** The settlement whose land {@code pos} is in ({@link Land}; without territories, the nearest within its reach), or null. */
   public static @Nullable Settlement at(ServerLevel level, BlockPos pos) {
      if (Land.on()) {
         return Land.at(level, pos);
      }

      Settlement best = null;
      double bestD = REACH * REACH;
      for (Settlement s : settlements(level)) {
         double dx = s.bell().getX() - pos.getX();
         double dz = s.bell().getZ() - pos.getZ();
         double d = dx * dx + dz * dz;
         if (d < bestD && Math.abs(s.bell().getY() - pos.getY()) < 48) {
            bestD = d;
            best = s;
         }
      }

      return best;
   }

   /** {@code v}'s settlement: its bell's, or the one it stands in; null if none. */
   public static @Nullable Settlement of(ServerLevel level, Villager v) {
      var bell = v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos);
      return at(level, bell.orElse(v.blockPosition()));
   }

   public static @Nullable Settlement byId(ServerLevel level, @Nullable UUID id) {
      if (id == null) {
         return null;
      }

      for (Settlement s : settlements(level)) {
         if (s.id().equals(id)) {
            return s;
         }
      }

      return null;
   }

   /** The settlement of {@code bell}: the one it is part of, or a new one, named and of its kingdom (found now). */
   public static Settlement found(ServerLevel level, BlockPos bell) {
      for (Settlement s : settlements(level)) {
         double dx = s.bell().getX() - bell.getX();
         double dz = s.bell().getZ() - bell.getZ();
         if (dx * dx + dz * dz < SAME * SAME && Math.abs(s.bell().getY() - bell.getY()) < 32) {
            return s;
         }
      }

      Kingdom k = Regions.on() ? Regions.at(level, bell) : kingdom(level, bell);
      Settlement s = new Settlement(UUID.randomUUID(), bell.immutable(), name(level, k, bell), k.key, level.getOverworldClockTime() / 24000L, "");
      List<Settlement> all = new ArrayList<>(settlements(level));
      all.add(s);
      save(level, all, saved(level).courts());
      return s;
   }

   /** The kingdom of the land about {@code pos}: by the kind of village it grows. */
   static Kingdom kingdom(ServerLevel level, BlockPos pos) {
      var biome = level.getBiome(pos);
      if (biome.is(BiomeTags.HAS_VILLAGE_DESERT)) {
         return Kingdom.SUNREACH;
      }

      if (biome.is(BiomeTags.HAS_VILLAGE_SAVANNA)) {
         return Kingdom.AMBERVALE;
      }

      if (biome.is(BiomeTags.HAS_VILLAGE_SNOWY)) {
         return Kingdom.WHITECREST;
      }

      if (biome.is(BiomeTags.HAS_VILLAGE_TAIGA)) {
         return Kingdom.THORNWALD;
      }

      return Kingdom.ALDERMERE;
   }

   /** A name for a settlement of {@code k} at {@code bell}, not one its kingdom has already. */
   static String name(ServerLevel level, Kingdom k, BlockPos bell) {
      long seed = bell.asLong() ^ 0x5E771EL;
      for (int tries = 0; tries < 30; tries++) {
         int h = Seeds.mix(new UUID(seed, tries), 0x4E414D45L);
         String name = k.heads[h % k.heads.length] + k.tails[(h / k.heads.length) % k.tails.length];
         boolean taken = false;
         for (Settlement s : settlements(level)) {
            taken |= s.name().equals(name);
         }

         if (!taken) {
            return name;
         }
      }

      return k.heads[0] + k.tails[0] + " " + (settlements(level).size() + 1);
   }

   // ---- every ten seconds: settlements found by their bells; every second: players coming into them

   public static void tick(MinecraftServer server) {
      if (!on()) {
         return;
      }

      int t = server.getTickCount();
      for (ServerLevel level : server.getAllLevels()) {
         if (t % 200 == 0) {
            for (Villager v : level.getEntities(EntityTypes.VILLAGER, Villager::isAlive)) {
               v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension())
                  .ifPresent(g -> found(level, g.pos()));
            }

            grow(level);
         }

         if (t % 20 == 0) {
            for (ServerPlayer p : level.players()) {
               enter(level, p);
               Land.cross(level, p);
            }
         }

         if (t % 600 == 300) {
            // border posts, where roads leave the settlements' lands (as far as they are loaded)
            for (Settlement s : settlements(level)) {
               if (live(level, s.bell())) {
                  Land.posts(level, s);
               }
            }
         }
      }

      if (t % 100 == 0) {
         Crown.tick(server);
      }
   }

   /** {@code p} where they are: coming into a settlement, its name and kingdom shown them. */
   public static void enter(ServerLevel level, ServerPlayer p) {
      Settlement s = at(level, p.blockPosition());
      UUID was = IN.get(p.getUUID());
      UUID now = s == null ? null : s.id();
      if (java.util.Objects.equals(was, now)) {
         return;
      }

      if (now == null) {
         IN.remove(p.getUUID());
         return;
      }

      IN.put(p.getUUID(), now);
      Kingdom k = s.realm();
      boolean capital = Crown.capital(level, k) != null && Crown.capital(level, k).id().equals(s.id());
      String knight = Crown.knighted(level, k, p) ? "Welcome home, Ser " + p.getName().getString() + " · " : "";
      p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 15));
      p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(s.name()).withStyle(k.colour)));
      p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(knight + (capital ? "Capital of " + k.full()
         : cap(Products.article(s.size())) + " " + s.size() + " of " + k.full())).withStyle(ChatFormatting.GRAY)));
   }

   /** The settlement {@code p} was last seen coming into, or null. */
   public static @Nullable UUID in(ServerPlayer p) {
      return IN.get(p.getUUID());
   }

   // ---- telling of it

   /** What {@code v} says asked where it lives, or what this place is ("what is this place?", "which kingdom?"); null if not asked. */
   public static @Nullable String heard(ServerLevel level, Villager v, String norm) {
      if (!on()) {
         return null;
      }

      String padded = " " + norm + " ";
      Settlement s = of(level, v);
      RandomSource r = v.getRandom();
      if (has(padded, "where am i", "what is this place", "whats this place", "what place is this", "whats this village", "what is this village",
         "what village is this", "what town is this", "whats this town called", "whats the name of this village",
         "what is this village called", "what is this town called")) {
         if (s == null) {
            return pick(r, "Out here? Nowhere with a name, I'm afraid.", "Just a few houses. Nobody's given it a name.");
         }

         return pick(r, "This is " + s.name() + ", in " + s.realm().full() + ".", s.name() + "! " + (Crown.isCapital(level, s) ? "The capital of "
            + s.realm().said + ", no less." : cap(Products.article(s.size())) + " " + s.size() + " of " + s.realm().said + "."), "You're in " + s.name() + ". Welcome!");
      }

      if (has(padded, "which kingdom", "what kingdom", "whose land", "what realm", "which realm", "what country")) {
         return s == null ? "No kingdom's, out here." : pick(r, "This is " + s.realm().full() + ".", s.realm().said + ". " + Crown.ruler(level, s.realm()));
      }

      return null;
   }

   /** For its persona (the language model): where it lives, in a sentence; "" if it lives nowhere with a name. */
   public static String persona(ServerLevel level, Villager v) {
      Settlement s = of(level, v);
      if (s == null) {
         return "";
      }

      return "You live in " + s.name() + (Crown.isCapital(level, s) ? ", the capital of " : ", " + Products.article(s.size()) + " " + s.size() + " of ")
         + s.realm().full() + ". "
         + Crown.persona(level, s.realm(), v) + "\n";
   }

   /** For the ledger: its settlement and kingdom ("Oakhollow, Kingdom of Aldermere (capital; Sovereign Hester)"), or "". */
   public static String said(ServerLevel level, BlockPos at) {
      Settlement s = at(level, at);
      if (s == null) {
         return "";
      }

      return s.name() + ", " + Products.article(s.size()) + " " + s.size() + " of " + s.realm().full().replaceFirst("^the ", "") + (Crown.isCapital(level, s)
         ? " (capital" + Crown.sovereignSaid(level, s.realm()) + ")" : "");
   }

   /** /wildminds kingdoms: each kingdom, its settlements, capital, court and knights. */
   public static int list(net.minecraft.commands.CommandSourceStack source) {
      ServerLevel level = source.getLevel();
      List<Settlement> all = settlements(level);
      if (all.isEmpty()) {
         source.sendFailure(Component.literal("No settlements are known yet (they are found by their bells, as villagers meet at them)."));
         return 0;
      }

      for (Kingdom k : Kingdom.values()) {
         List<String> names = new ArrayList<>();
         for (Settlement s : all) {
            if (s.realm() == k) {
               String held = HELD_BACK.get(s.id());
               names.add(s.name() + " (" + (Crown.isCapital(level, s) ? "capital, " : "") + s.size() + (Land.on() ? ", " + Land.chunks(level, s) + " chunks of land"
                  : "") + (Pyramid.on() ? ", " + Pyramid.farms(level, s.bell()) + " farms" : "") + (held == null ? "" : "; a " + held.replace(": ", " wants ")) + ")");
            }
         }

         if (names.isEmpty()) {
            continue;
         }

         source.sendSuccess(() -> Component.literal(k.full().replaceFirst("^the ", "")).withStyle(k.colour)
            .append(Component.literal(": " + String.join(", ", names)).withStyle(ChatFormatting.GRAY)), false);
         String court = Crown.said(level, k);
         if (!court.isEmpty()) {
            source.sendSuccess(() -> Component.literal("  " + court).withStyle(ChatFormatting.DARK_AQUA), false);
         }
      }

      return all.size();
   }

   static boolean has(String padded, String... phrases) {
      for (String s : phrases) {
         if (padded.contains(" " + s + " ")) {
            return true;
         }
      }

      return false;
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }

   /** Tests: forgets where players were. */
   public static void forget(ServerPlayer p) {
      IN.remove(p.getUUID());
      Land.forget(p);
   }

   static Optional<UUID> opt(@Nullable UUID id) {
      return Optional.ofNullable(id);
   }
}

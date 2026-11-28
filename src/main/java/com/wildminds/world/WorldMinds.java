package com.wildminds.world;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.WildMinds;
import com.wildminds.village.Realm;
import com.wildminds.village.Routes;
import com.wildminds.village.Wilds;
import com.wildminds.worldengine.Drive;
import com.wildminds.worldengine.Drives;
import com.wildminds.worldengine.Representation;
import com.wildminds.worldengine.Reservoirs;
import com.wildminds.worldengine.WorldMind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Gives the world its mind (Wild Minds, the World Engine): the overworld gets one as the server starts, which ticks with
 * it, thinks once a second, and is in charge of what happens in it (WorldEvents). Its lookout tells it where each player
 * is (which settlement, the surface or under it, under the open sky, which biome) and what is near them for its events
 * to be about: the bell of the settlement they are in, a bandit camp not yet cleared near it, a finished road; and what
 * the world is like: whether the weather is its to change (the game rule), night, a peaceful world. What it remembers
 * (its pressures, how each player has fared, what has happened) is saved with the world.
 */
public final class WorldMinds {
   /** A player it remembers. */
   public record Known(UUID id, String name, float hardship, long watched, long lastHappened) {
      static final Codec<Known> CODEC = RecordCodecBuilder.create(i -> i.group(
         UUIDUtil.CODEC.fieldOf("id").forGetter(Known::id),
         Codec.STRING.optionalFieldOf("name", "").forGetter(Known::name),
         Codec.FLOAT.optionalFieldOf("hardship", 0.0F).forGetter(Known::hardship),
         Codec.LONG.optionalFieldOf("watched", 0L).forGetter(Known::watched),
         Codec.LONG.optionalFieldOf("lastHappened", Long.MIN_VALUE / 2).forGetter(Known::lastHappened)
      ).apply(i, Known::new));
   }

   /** Something that happened. */
   public record Past(String what, String who, BlockPos at, long when, String said, String name) {
      static final Codec<Past> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.STRING.fieldOf("what").forGetter(Past::what),
         Codec.STRING.optionalFieldOf("who", "").forGetter(Past::who),
         BlockPos.CODEC.fieldOf("at").forGetter(Past::at),
         Codec.LONG.fieldOf("when").forGetter(Past::when),
         Codec.STRING.optionalFieldOf("said", "").forGetter(Past::said),
         Codec.STRING.optionalFieldOf("name", "").forGetter(Past::name)
      ).apply(i, Past::new));
   }

   /** All it remembers: its pressures (by name), the players, what has happened (newest first). */
   public record Saved(Map<String, Float> pressures, List<Known> known, List<Past> history) {
      public static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("pressures", Map.of()).forGetter(Saved::pressures),
         Known.CODEC.listOf().optionalFieldOf("known", List.of()).forGetter(Saved::known),
         Past.CODEC.listOf().optionalFieldOf("history", List.of()).forGetter(Saved::history)
      ).apply(i, Saved::new));
   }

   public static final AttachmentType<Saved> MIND = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "world_mind"),
      b -> b.persistent(Saved.CODEC));
   private static final Map<ServerLevel, WorldMind> MINDS = new java.util.WeakHashMap<>();
   /** The temper each was made with (the settings'): changed, the mind is made again, remembering what it did. */
   private static final Map<WorldMind, float[]> TEMPERS = new java.util.WeakHashMap<>();
   /** Tests only: when set, no event begins of its own accord (the tests begin those they want). */
   public static boolean QUIET = false;
   /** What each mind foresees it will do (its tellings, drawn ahead, by event), and the telling of each event as it was last told. */
   private static final Map<WorldMind, Map<String, Telling>> FORESEEN = new java.util.WeakHashMap<>();
   private static final Map<WorldMind, Map<String, Telling>> TOLD = new java.util.WeakHashMap<>();
   /** How long a telling drawn ahead keeps (ticks): ten minutes. */
   static final long KEEPS = 12000L;
   /** How strongly an event must be wanted for the world to foresee it (the quiet holds against a bid of 0.104). */
   static final float FORESEE = 0.05F;

   private WorldMinds() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(MIND);
   }

   public static boolean on() {
      return Config.get.world.enabled;
   }

   /** Whether the World Engine sets the caravans out on the roads (else they set out by the clock). */
   public static boolean caravansInCharge() {
      return on() && Config.get.world.caravans && Config.get.world.eventRate > 0.0;
   }

   /** The mind of {@code level}, if it has one. */
   public static @Nullable WorldMind of(ServerLevel level) {
      return MINDS.get(level);
   }

   /** The mind of {@code level} (the overworld's: made now, if it had none). */
   public static @Nullable WorldMind mind(ServerLevel level) {
      if (level != level.getServer().overworld()) {
         return null;
      }

      return MINDS.computeIfAbsent(level, WorldMinds::make);
   }

   /**
    * Tests: a mind of {@code level} of its own (not the world's, nor saved; it remembers nothing, and the test ticks it),
    * with {@code temper} (by trait, -1 drawn), Wild Minds' events and its lookout.
    */
   public static WorldMind fresh(ServerLevel level, float[] temper) {
      WorldMind mind = new WorldMind(level, temper, Drives.all(), WorldEvents.all(), () -> 1.0).lookout(WorldMinds::look);
      mind.permits = d -> true;
      return mind;
   }

   static WorldMind make(ServerLevel level) {
      WorldMind mind = new WorldMind(level, Config.get.world.temper.values(), Drives.all(), WorldEvents.all(), () -> Config.get.world.eventRate)
         .lookout(WorldMinds::look)
         .senses(new WorldMind.Senses() {
            @Override
            public void happened(WorldMind m, WorldMind.Happening h) {
               WildMinds.LOGGER.info("Wild Minds world: {}{} at {} {} {}", h.what(), h.who().isEmpty() ? "" : " (" + h.who() + ")", h.at().getX(), h.at().getY(),
                  h.at().getZ());
               keep(m);
            }
         });
      mind.permits = d -> Drives.QUIET.equals(d) || !QUIET && allowed(d);
      restore(mind);
      TEMPERS.put(mind, Config.get.world.temper.values());
      return mind;
   }

   /** Whether the settings allow {@code event}. */
   public static boolean allowed(String event) {
      var w = Config.get.world;
      return switch (event) {
         case Drives.STORM -> w.storms;
         case Drives.RAID -> w.raids && Wilds.on();
         case Drives.MIGRATION -> w.migrations && Config.get.animals.enabled;
         case Drives.STAR -> w.fallingStars;
         case Drives.HARVEST -> w.harvests;
         case Drives.CARAVAN -> w.caravans && Routes.on();
         default -> true;
      };
   }

   public static void tick(MinecraftServer server) {
      if (!on()) {
         return;
      }

      ServerLevel level = server.overworld();
      WorldMind mind = mind(level);
      if (mind == null) {
         return;
      }

      if (mind.age() % 100L == 50L && !java.util.Arrays.equals(TEMPERS.get(mind), Config.get.world.temper.values())) {
         // (its temper set otherwise: made again, remembering what it did)
         mind.reset();
         keep(mind);
         MINDS.remove(level);
         mind = mind(level);
      }

      if (mind.age() % 100L == 0L) {
         // (the world as a whole, before it looks at whom it holds)
         mind.weatherFree = level.getGameRules().get(GameRules.ADVANCE_WEATHER) && !level.isRaining();
         mind.night = level.isDarkOutside();
         mind.peaceful = level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;
         mind.roadNear = mind.knowledge().anySite(Drives.ROAD);
      }

      mind.tick();
      if (mind.age() % WorldMind.THINK_EVERY == 2L) {
         foresee(mind);
      }

      if (mind.age() % 200L == 7L) {
         keep(mind);
      }
   }

   // ---- its tellings

   /**
    * How {@code drive}'s event goes, now it begins, about its subject at {@code at}: as the world foresaw it (the same
    * event about the same one, lately drawn), or drawn now, the model asked for it as it goes.
    */
   public static Telling telling(WorldMind mind, Drive drive, BlockPos at) {
      Representation r = drive.subject();
      UUID about = r == null ? null : r.id();
      Map<String, Telling> f = FORESEEN.get(mind);
      Telling t = f == null ? null : f.remove(drive.id());
      if (t == null || !java.util.Objects.equals(t.about, about) || mind.now() - t.drawn > KEEPS) {
         t = Storyteller.draw(mind, drive.id(), r, at);
         Bard.imagine(mind, t);
      }

      t.begun = true;
      TOLD.computeIfAbsent(mind, k -> new java.util.HashMap<>()).put(drive.id(), t);
      return t;
   }

   /** The world foresees what it is about to do: the event most wanted is drawn ahead, and the model asked to tell it. */
   static void foresee(WorldMind mind) {
      Drive d = mind.leading(FORESEE);
      if (d == null || d.needsASubject() && d.subject() == null) {
         return;
      }

      Representation r = d.subject();
      Telling t = FORESEEN.getOrDefault(mind, Map.of()).get(d.id());
      if (t != null && java.util.Objects.equals(t.about, r == null ? null : r.id()) && mind.now() - t.drawn <= KEEPS) {
         // (foreseen already: the model asked, if it was busy before)
         Bard.imagine(mind, t);
         return;
      }

      BlockPos at = r != null ? r.pos() : mind.knowledge().present().stream().findFirst().map(Representation::pos).orElse(mind.level().getRespawnData().pos());
      foresee(mind, d.id(), r, at);
   }

   /** {@code event} about {@code r} at {@code at} foreseen now (drawn, and the model asked to tell it); the telling. */
   public static Telling foresee(WorldMind mind, String event, @Nullable Representation r, BlockPos at) {
      Telling t = Storyteller.draw(mind, event, r, at);
      FORESEEN.computeIfAbsent(mind, k -> new java.util.HashMap<>()).put(event, t);
      Bard.imagine(mind, t);
      return t;
   }

   /** What {@code mind} foresees of {@code event}, if anything (tests). */
   public static @Nullable Telling foreseen(WorldMind mind, String event) {
      return FORESEEN.getOrDefault(mind, Map.of()).get(event);
   }

   /** How {@code event} went the last time {@code mind} brought it about (tests, and what villagers are told). */
   public static @Nullable Telling told(WorldMind mind, String event) {
      return TOLD.getOrDefault(mind, Map.of()).get(event);
   }

   /** What it sees of {@code p}: where they are, and the places near them. */
   static void look(WorldMind mind, ServerPlayer p, Representation r) {
      ServerLevel level = mind.level();
      BlockPos at = p.blockPosition();
      if (!level.hasChunk(at.getX() >> 4, at.getZ() >> 4)) {
         // (where nothing is loaded it sees nothing, and loads nothing)
         return;
      }

      Realm.Settlement in = Realm.on() ? Realm.at(level, at) : null;
      boolean openSky = level.canSeeSky(BlockPos.containing(p.getEyePosition()));
      boolean surface = openSky || at.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 8;
      String biome = level.getBiome(at).unwrapKey().map(k -> k.identifier().toString()).orElse("");
      r.where(in == null ? null : in.id(), in == null ? "" : in.name(), surface, openSky, biome);
      r.site(Drives.BELL, in == null ? null : in.bell());
      // a camp not yet cleared, of a settlement they are in or near, its middle loaded
      BlockPos camp = null;
      if (Wilds.on()) {
         double best = Double.MAX_VALUE;
         for (Realm.Settlement s : Realm.settlements(level)) {
            if (!s.bell().closerThan(at, 160.0)) {
               continue;
            }

            Wilds.Feature f = Wilds.camp(level, s);
            if (f != null && level.isPositionEntityTicking(f.centre()) && s.bell().distSqr(at) < best) {
               best = s.bell().distSqr(at);
               camp = f.centre();
            }
         }
      }

      r.site(Drives.CAMP, camp);
      Routes.Near road = Routes.on() ? Routes.nearRoad(level, at, 96.0) : null;
      r.site(Drives.ROAD, road == null ? null : road.at());
   }

   // ---- what it is told

   /** {@code p} was hurt by {@code amount}. */
   public static void hurt(ServerPlayer p, float amount) {
      WorldMind mind = on() && p.level() instanceof ServerLevel l ? of(l.getServer().overworld()) : null;
      if (mind != null) {
         mind.knowledge().hurt(p, amount);
      }
   }

   /** {@code p} died. */
   public static void died(ServerPlayer p) {
      WorldMind mind = on() && p.level() instanceof ServerLevel l ? of(l.getServer().overworld()) : null;
      if (mind != null) {
         mind.knowledge().died(p);
      }
   }

   // ---- remembered

   static void restore(WorldMind mind) {
      Saved saved = mind.level().getAttached(MIND);
      if (saved == null) {
         return;
      }

      saved.pressures().forEach((k, v) -> mind.reservoirs().set(k, v));
      for (Known k : saved.known()) {
         mind.knowledge().restore(k.id(), k.name(), k.hardship(), k.watched(), k.lastHappened());
      }

      for (Past h : saved.history()) {
         mind.remember(new WorldMind.Happening(h.what(), h.who(), h.at(), h.when(), h.said(), h.name()));
      }
   }

   /** The world keeps what its mind would remember. */
   public static void keep(WorldMind mind) {
      Map<String, Float> pressures = new java.util.LinkedHashMap<>();
      for (String name : Reservoirs.ALL) {
         pressures.put(name, mind.reservoirs().level(name));
      }

      List<Known> known = new ArrayList<>();
      for (Representation r : mind.knowledge().all()) {
         known.add(new Known(r.id(), r.name(), r.hardship(), r.watched(), r.lastHappened()));
      }

      List<Past> history = new ArrayList<>();
      for (WorldMind.Happening h : mind.history()) {
         history.add(new Past(h.what(), h.who(), h.at(), h.when(), h.said(), h.name()));
      }

      mind.level().setAttached(MIND, new Saved(pressures, known, history));
   }

   /** The server stopping: each world keeps what it remembers, and what it was doing ends. */
   public static void stopping(MinecraftServer server) {
      for (WorldMind mind : new ArrayList<>(MINDS.values())) {
         mind.reset();
         keep(mind);
      }

      MINDS.clear();
   }

   /** Tests: the mind of {@code level} forgotten (what it remembered forgotten too); made anew when next asked for. */
   public static void forget(ServerLevel level) {
      WorldMind old = MINDS.remove(level);
      if (old != null) {
         old.reset();
      }

      level.removeAttached(MIND);
   }

   // ---- told of

   /** What a villager at {@code at} says asked for news, of what the world did near it lately; null if nothing. */
   public static @Nullable String news(ServerLevel level, BlockPos at) {
      WorldMind mind = on() ? of(level) : null;
      return mind == null ? null : news(mind, at);
   }

   /** The same, of {@code mind}'s history. */
   public static @Nullable String news(WorldMind mind, BlockPos at) {
      ServerLevel level = mind.level();
      long now = mind.now();
      for (WorldMind.Happening h : mind.history()) {
         if (now - h.when() > 24000L || !h.at().closerThan(at, 256.0)) {
            continue;
         }

         String where = "about " + Math.max(10L, Math.round(Math.sqrt(at.distSqr(h.at())) / 10.0) * 10L) + " blocks to the "
            + WorldEvents.compass(at, h.at());
         Realm.Settlement s = Drives.RAID.equals(h.what()) ? Realm.at(level, h.at()) : null;
         String said = Storyteller.news(h, where, now - h.when(), s == null || Wilds.camp(level, s) == null);
         if (said != null) {
            return said;
         }
      }

      return null;
   }

   /** For a villager's persona (the language model's): what the world has done near {@code at} lately, in a sentence; "" if nothing. */
   public static String persona(ServerLevel level, BlockPos at) {
      WorldMind mind = on() ? of(level) : null;
      if (mind == null) {
         return "";
      }

      List<String> said = new ArrayList<>();
      for (WorldMind.Happening h : mind.history()) {
         String s = mind.now() - h.when() <= 48000L && h.at().closerThan(at, 320.0) ? Storyteller.summary(h) : null;
         if (s != null && said.size() < 3) {
            long blocks = Math.max(10L, Math.round(Math.sqrt(at.distSqr(h.at())) / 10.0) * 10L);
            said.add(s + (Drives.STORM.equals(h.what()) ? "" : ", about " + blocks + " blocks to the " + WorldEvents.compass(at, h.at())));
         }
      }

      return said.isEmpty() ? "" : "Lately, near here: " + String.join("; ", said) + ".\n";
   }

   // ---- /wildminds world

   /** {@code /wildminds world}: the world's mind; {@code /wildminds world start <event>}: an event begun now. */
   public static LiteralArgumentBuilder<CommandSourceStack> command() {
      return Commands.literal("world").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
         .executes(WorldMinds::show)
         .then(Commands.literal("start").then(Commands.argument("event", StringArgumentType.word())
            .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Drives.EVENTS, b))
            .executes(ctx -> start(ctx, StringArgumentType.getString(ctx, "event")))));
   }

   static int show(CommandContext<CommandSourceStack> ctx) {
      CommandSourceStack source = ctx.getSource();
      WorldMind mind = on() ? mind(source.getServer().overworld()) : null;
      if (mind == null) {
         source.sendFailure(Component.translatable("commands.wildminds.world.off"));
         return 0;
      }

      source.sendSuccess(() -> Component.translatable("commands.wildminds.world.of"), false);
      for (String line : mind.describe()) {
         source.sendSuccess(() -> Component.translatable("commands.wildminds.mind.line", line), false);
      }

      // what it foresees, drawn ahead (and whether the model has told it)
      for (Telling t : FORESEEN.getOrDefault(mind, Map.of()).values()) {
         String line = "foresees: " + t + (Bard.on() ? "" : " (no model)");
         source.sendSuccess(() -> Component.translatable("commands.wildminds.mind.line", line), false);
      }

      return 1;
   }

   static int start(CommandContext<CommandSourceStack> ctx, String event) {
      CommandSourceStack source = ctx.getSource();
      WorldMind mind = on() ? mind(source.getServer().overworld()) : null;
      if (mind == null) {
         source.sendFailure(Component.translatable("commands.wildminds.world.off"));
         return 0;
      }

      if (!Drives.EVENTS.contains(event)) {
         source.sendFailure(Component.translatable("commands.wildminds.world.unknown", event, String.join(", ", Drives.EVENTS)));
         return 0;
      }

      // (about the one who asked, as the world sees them now)
      Representation who = source.getEntity() instanceof ServerPlayer p && p.level() == mind.level() ? mind.look(p) : null;

      boolean begun = mind.force(event, who);
      if (!begun) {
         source.sendFailure(Component.translatable("commands.wildminds.world.cannot", event));
         return 0;
      }

      source.sendSuccess(() -> Component.translatable("commands.wildminds.world.started", event), true);
      return 1;
   }
}

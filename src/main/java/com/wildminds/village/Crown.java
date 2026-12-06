package com.wildminds.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Families;
import com.wildminds.villager.Life;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The crown. Each kingdom's biggest settlement (by the villagers living about its bell, once it has a good few) is its
 * capital, and its most respected villager (the most skilled in its trade) is crowned its Sovereign at the capital's
 * bell, the town gathered round; the next most respected is made the Sovereign's Hand, and a smith (or the next) its
 * Commander. The Sovereign gone, its heir succeeds: a grown child, else its Hand, else the most respected. Of a morning
 * the Sovereign may decree a feast at the bell that evening, or a market day in the capital. A player in good standing
 * with the Sovereign may ask to be knighted: "Ser Steve, Knight of Aldermere" thereafter, greeted so coming into the
 * kingdom's settlements, and given a tenth off its villagers' prices. All saved with the world (with the settlements).
 */
public final class Crown {
   /**
    * A kingdom's court: its capital (a settlement), its Sovereign, Hand and Commander (and their names), when the Sovereign
    * was crowned, its knights, the day of its last decree and what it was, and the last Sovereign to die.
    */
   public record Court(String kingdom, Optional<UUID> capital, Optional<UUID> sovereign, String sovereignName, Optional<UUID> hand, String handName,
      Optional<UUID> commander, String commanderName, long crowned, List<UUID> knights, List<String> knightNames, long decreed, String decree,
      String fallen) {
      static final Codec<Court> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.STRING.fieldOf("kingdom").forGetter(Court::kingdom),
         UUIDUtil.CODEC.optionalFieldOf("capital").forGetter(Court::capital),
         UUIDUtil.CODEC.optionalFieldOf("sovereign").forGetter(Court::sovereign),
         Codec.STRING.optionalFieldOf("sovereign_name", "").forGetter(Court::sovereignName),
         UUIDUtil.CODEC.optionalFieldOf("hand").forGetter(Court::hand),
         Codec.STRING.optionalFieldOf("hand_name", "").forGetter(Court::handName),
         UUIDUtil.CODEC.optionalFieldOf("commander").forGetter(Court::commander),
         Codec.STRING.optionalFieldOf("commander_name", "").forGetter(Court::commanderName),
         Codec.LONG.optionalFieldOf("crowned", 0L).forGetter(Court::crowned),
         UUIDUtil.CODEC.listOf().optionalFieldOf("knights", List.of()).forGetter(Court::knights),
         Codec.STRING.listOf().optionalFieldOf("knight_names", List.of()).forGetter(Court::knightNames),
         Codec.LONG.optionalFieldOf("decreed", -1L).forGetter(Court::decreed),
         Codec.STRING.optionalFieldOf("decree", "").forGetter(Court::decree),
         Codec.STRING.optionalFieldOf("fallen", "").forGetter(Court::fallen)
      ).apply(i, Court::new));

      static Court empty(Realm.Kingdom k) {
         return new Court(k.key, Optional.empty(), Optional.empty(), "", Optional.empty(), "", Optional.empty(), "", 0L, List.of(), List.of(), -1L, "", "");
      }

      Court withCapital(@Nullable UUID c) {
         return new Court(this.kingdom, Optional.ofNullable(c), this.sovereign, this.sovereignName, this.hand, this.handName, this.commander,
            this.commanderName, this.crowned, this.knights, this.knightNames, this.decreed, this.decree, this.fallen);
      }

      Court withCourt(@Nullable Villager s, @Nullable Villager h, @Nullable Villager c, long crowned) {
         return new Court(this.kingdom, this.capital, id(s), name(s), id(h), name(h), id(c), name(c), crowned, this.knights, this.knightNames,
            this.decreed, this.decree, this.fallen);
      }

      Court without(UUID gone, String fallenName) {
         boolean sov = this.sovereign.map(gone::equals).orElse(false);
         return new Court(this.kingdom, this.capital, sov ? Optional.empty() : this.sovereign, sov ? "" : this.sovereignName,
            this.hand.map(gone::equals).orElse(false) ? Optional.empty() : this.hand, this.hand.map(gone::equals).orElse(false) ? "" : this.handName,
            this.commander.map(gone::equals).orElse(false) ? Optional.empty() : this.commander,
            this.commander.map(gone::equals).orElse(false) ? "" : this.commanderName, this.crowned, this.knights, this.knightNames, this.decreed,
            this.decree, sov ? fallenName : this.fallen);
      }

      Court withKnight(Player p) {
         List<UUID> ids = new ArrayList<>(this.knights);
         List<String> names = new ArrayList<>(this.knightNames);
         ids.add(p.getUUID());
         names.add(p.getName().getString());
         return new Court(this.kingdom, this.capital, this.sovereign, this.sovereignName, this.hand, this.handName, this.commander, this.commanderName,
            this.crowned, ids, names, this.decreed, this.decree, this.fallen);
      }

      Court withDecree(long day, String decree) {
         return new Court(this.kingdom, this.capital, this.sovereign, this.sovereignName, this.hand, this.handName, this.commander, this.commanderName,
            this.crowned, this.knights, this.knightNames, day, decree, this.fallen);
      }

      static Optional<UUID> id(@Nullable Villager v) {
         return v == null ? Optional.empty() : Optional.of(v.getUUID());
      }

      static String name(@Nullable Villager v) {
         return v == null ? "" : Names.of(v);
      }
   }

   /** A coronation or a feast under way at a capital's bell: who is crowned, the guests, when it began, how far along. */
   static final class Ceremony {
      final Realm.Kingdom kingdom;
      final BlockPos bell;
      final @Nullable Villager crowned;
      final List<Villager> guests = new ArrayList<>();
      final long began;
      final long length;
      int stage;

      Ceremony(Realm.Kingdom kingdom, BlockPos bell, @Nullable Villager crowned, long began, long length) {
         this.kingdom = kingdom;
         this.bell = bell;
         this.crowned = crowned;
         this.began = began;
         this.length = length;
      }
   }

   private static final List<Ceremony> CEREMONIES = new ArrayList<>();
   /** Each kingdom's heir, named at its Sovereign's death (a grown child), for the next coronation. */
   private static final Map<Realm.Kingdom, UUID> HEIRS = new HashMap<>();
   /** News to be told a little later (after what was said that brought it about): where, when, what. */
   private static final List<Later> LATER = new ArrayList<>();

   record Later(ServerLevel level, BlockPos at, long when, Component what) {
   }

   private Crown() {
   }

   public static boolean on() {
      return Realm.on() && Config.get.villages.crown;
   }

   static Court court(ServerLevel level, Realm.Kingdom k) {
      for (Court c : Realm.saved(level).courts()) {
         if (c.kingdom().equals(k.key)) {
            return c;
         }
      }

      return Court.empty(k);
   }

   static void put(ServerLevel level, Court court) {
      List<Court> all = new ArrayList<>();
      for (Court c : Realm.saved(level).courts()) {
         if (!c.kingdom().equals(court.kingdom())) {
            all.add(c);
         }
      }

      all.add(court);
      Realm.save(level, Realm.settlements(level), all);
   }

   public static Court courtOf(ServerLevel level, Realm.Kingdom k) {
      return court(level, k);
   }

   public static Realm.@Nullable Settlement capital(ServerLevel level, Realm.Kingdom k) {
      return Realm.byId(level, court(level, k).capital().orElse(null));
   }

   public static boolean isCapital(ServerLevel level, Realm.Settlement s) {
      return court(level, s.realm()).capital().map(s.id()::equals).orElse(false);
   }

   public static boolean knighted(ServerLevel level, Realm.Kingdom k, Player p) {
      return court(level, k).knights().contains(p.getUUID());
   }

   /**
    * The grown villagers of the settlement of {@code bell}: those whose meeting place is its bell (or another of its bells),
    * and, with none remembered, those standing close about it.
    */
   static List<Villager> people(ServerLevel level, BlockPos bell) {
      return com.wildminds.folk.Folk.near(level, new AABB(bell).inflate(64.0, 24.0, 64.0), v -> {
         if (!v.isAlive() || v.isBaby()) {
            return false;
         }

         var meet = v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension());
         if (meet.isPresent()) {
            BlockPos m = meet.get().pos();
            double dx = m.getX() - bell.getX();
            double dz = m.getZ() - bell.getZ();
            return dx * dx + dz * dz < Realm.SAME * Realm.SAME && Math.abs(m.getY() - bell.getY()) < 32;
         }

         return v.blockPosition().closerThan(bell, 24.0) && Math.abs(v.getBlockY() - bell.getY()) <= 4;
      });
   }

   static @Nullable Villager find(ServerLevel level, Optional<UUID> id) {
      return id.isPresent() && level.getEntity(id.get()) instanceof com.wildminds.folk.WildFolk v && v.isAlive() ? v : null;
   }

   // ---- every five seconds: capitals, coronations, decrees

   public static void tick(MinecraftServer server) {
      if (!on()) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         for (Realm.Kingdom k : Realm.Kingdom.values()) {
            List<Realm.Settlement> ours = new ArrayList<>();
            for (Realm.Settlement s : Realm.settlements(level)) {
               if (s.realm() == k) {
                  ours.add(s);
               }
            }

            if (!ours.isEmpty()) {
               rule(level, k, ours);
            }
         }
      }
   }

   /**
    * Tests only: when set, only these settlements may be capitals. (The test world's arenas stand close together, so its
    * bells would gather other tests' villagers into a town, and a coronation there would call them away from their work.)
    */
   public static java.util.@Nullable Set<UUID> ONLY = null;

   static void rule(ServerLevel level, Realm.Kingdom k, List<Realm.Settlement> ours) {
      Court court = court(level, k);
      // the capital: the biggest of its settlements (as far as they are about), once it has a good few
      Realm.Settlement capital = Realm.byId(level, court.capital().orElse(null));
      int most = Config.get.villages.crownMinimum - 1;
      Realm.Settlement biggest = null;
      int capitalPeople = -1;
      for (Realm.Settlement s : ours) {
         if (!Realm.live(level, s.bell()) || ONLY != null && !ONLY.contains(s.id())) {
            continue;
         }

         int n = people(level, s.bell()).size();
         if (capital != null && s.id().equals(capital.id())) {
            capitalPeople = n;
         }

         if (n > most) {
            most = n;
            biggest = s;
         }
      }

      if (biggest != null && (capital == null || capitalPeople == 0)) {
         capital = biggest;
         court = court.withCapital(capital.id());
         put(level, court);
      }

      if (capital == null || !Realm.live(level, capital.bell())) {
         return;
      }

      // no Sovereign: one crowned (a ceremony at the bell)
      if (court.sovereign().isEmpty() && capitalPeople >= Config.get.villages.crownMinimum && !crowning(k)) {
         Villager next = successor(level, k, court, capital);
         if (next != null) {
            crown(level, k, capital, next);
         }

         return;
      }

      // a Hand or Commander gone: another appointed
      Villager sovereign = find(level, court.sovereign());
      if (sovereign != null && (court.hand().isEmpty() || court.commander().isEmpty()) && !crowning(k)) {
         appoint(level, k, capital, sovereign);
      }

      // of a morning, the Sovereign's decree for the day
      long clock = level.getOverworldClockTime();
      long day = clock / 24000L;
      long time = clock % 24000L;
      if (sovereign != null && Config.get.villages.decrees && court(level, k).decreed() != day && time >= 1000L && time < 3000L) {
         RandomSource r = level.getRandom();
         double roll = r.nextDouble();
         decree(level, k, roll < 0.35 ? "feast" : roll < 0.6 ? "market" : "");
      }

      // a feast at supper: the town to the bell
      Court now = court(level, k);
      if (now.decree().equals("feast") && now.decreed() == day && time >= 10800L && time < 10900L && !feasting(k)) {
         Ceremony feast = new Ceremony(k, capital.bell(), null, level.getGameTime(), 900L);
         feast.guests.addAll(people(level, capital.bell()));
         CEREMONIES.add(feast);
      }
   }

   static boolean crowning(Realm.Kingdom k) {
      for (Ceremony c : CEREMONIES) {
         if (c.kingdom == k && c.crowned != null) {
            return true;
         }
      }

      return false;
   }

   static boolean feasting(Realm.Kingdom k) {
      for (Ceremony c : CEREMONIES) {
         if (c.kingdom == k && c.crowned == null) {
            return true;
         }
      }

      return false;
   }

   /** Who is next to be crowned: the heir (a grown child of the last), else the Hand, else the most respected of the capital. */
   static @Nullable Villager successor(ServerLevel level, Realm.Kingdom k, Court court, Realm.Settlement capital) {
      UUID heir = HEIRS.get(k);
      if (heir != null && level.getEntity(heir) instanceof com.wildminds.folk.WildFolk v && v.isAlive() && !v.isBaby()) {
         return v;
      }

      Villager hand = find(level, court.hand());
      if (hand != null) {
         return hand;
      }

      return people(level, capital.bell()).stream().max(respect()).orElse(null);
   }

   /** The more skilled in its trade, the more respected (and, of two alike, the more experienced). */
   static Comparator<Villager> respect() {
      return Comparator.<Villager>comparingInt(v -> v.getVillagerData().level()).thenComparingInt(Villager::getVillagerXp)
         .thenComparing(v -> v.getUUID().toString(), Comparator.reverseOrder());
   }

   /** {@code next} to be crowned at {@code capital}'s bell: the town gathers, and in a while it is done. */
   public static void crown(ServerLevel level, Realm.Kingdom k, Realm.Settlement capital, Villager next) {
      Ceremony c = new Ceremony(k, capital.bell(), next, level.getGameTime(), 500L);
      for (Villager v : people(level, capital.bell())) {
         if (v != next && v.distanceToSqr(Vec3.atCenterOf(capital.bell())) < 48.0 * 48.0) {
            c.guests.add(v);
         }
      }

      CEREMONIES.add(c);
      tell(level, capital.bell(), Component.literal(Names.of(next) + " is to be crowned Sovereign of " + k.said + " at " + capital.name() + "'s bell!")
         .withStyle(k.colour));
      Speech.force(next, Net.SHOUT, Component.literal(pick(next.getRandom(), "To the bell, all of you!", "The people have chosen. To the bell!")), 70, 0);
   }

   /** The Sovereign's Hand and Commander, appointed from the capital's most respected (a smith, for Commander, if there is one). */
   static void appoint(ServerLevel level, Realm.Kingdom k, Realm.Settlement capital, Villager sovereign) {
      Court court = court(level, k);
      List<Villager> people = new ArrayList<>(people(level, capital.bell()));
      people.remove(sovereign);
      people.sort(respect().reversed());
      Villager hand = find(level, court.hand());
      if (hand == null && !people.isEmpty()) {
         hand = people.getFirst();
      }

      people.remove(hand);
      Villager commander = find(level, court.commander());
      if (commander == null) {
         for (Villager v : people) {
            var job = v.getVillagerData().profession();
            if (job.is(VillagerProfession.WEAPONSMITH) || job.is(VillagerProfession.ARMORER) || job.is(VillagerProfession.TOOLSMITH)) {
               commander = v;
               break;
            }
         }

         if (commander == null && !people.isEmpty()) {
            commander = people.getFirst();
         }
      }

      put(level, court.withCourt(sovereign, hand, commander, court.crowned()));
   }

   /** The ceremonies under way, each in turn (twice a second). */
   public static void ceremonies(MinecraftServer server) {
      LATER.removeIf(l -> {
         if (l.level().getGameTime() < l.when()) {
            return false;
         }

         tell(l.level(), l.at(), l.what());
         return true;
      });
      for (Iterator<Ceremony> it = CEREMONIES.iterator(); it.hasNext(); ) {
         Ceremony c = it.next();
         ServerLevel level = c.crowned != null ? (ServerLevel)c.crowned.level() : c.guests.isEmpty() ? null : (ServerLevel)c.guests.getFirst().level();
         if (level == null || (c.crowned != null && !c.crowned.isAlive())) {
            it.remove();
            continue;
         }

         long t = level.getGameTime() - c.began;
         if (t > c.length) {
            it.remove();
            continue;
         }

         Vec3 at = Vec3.atBottomCenterOf(c.bell);
         if (c.crowned != null) {
            Villager v = c.crowned;
            if (v.position().distanceTo(at.add(0.0, 0.0, 1.5)) > 1.2) {
               v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(at.add(0.0, 0.0, 1.5), 0.55F, 0));
            } else {
               v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
               v.getNavigation().stop();
            }
         }

         for (int i = 0; i < c.guests.size(); i++) {
            Villager g = c.guests.get(i);
            if (!g.isAlive()) {
               continue;
            }

            BlockPos spot = Market.spot(level, c.bell, Math.PI * 0.6 + i * Math.PI * 1.8 / Math.max(5, c.guests.size()));
            if (spot != null && g.position().distanceTo(Vec3.atBottomCenterOf(spot)) > 1.5) {
               g.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(spot, 0.55F, 0));
            }

            if (c.crowned != null) {
               g.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(c.crowned, true));
            }

            if (c.stage == 1 && g.getRandom().nextInt(8) == 0 && !Speech.spokeWithin(g, 120)) {
               Speech.say(g, Net.SPEECH, Component.literal(c.crowned != null ? pick(g.getRandom(), "Long live Sovereign " + Names.of(c.crowned) + "!",
                  "Long live the Sovereign!", "Hurrah for " + Names.of(c.crowned) + "!", "God save " + c.kingdom.said + "!")
                  : pick(g.getRandom(), "A toast to the Sovereign!", "What a feast!", "Pass the bread!", "Here's to " + c.kingdom.said + "!")), 60);
            }
         }

         RandomSource r = level.getRandom();
         if (c.crowned != null && c.stage == 0 && t >= 300L) {
            c.stage = 1;
            Villager v = c.crowned;
            Speech.force(v, Net.SPEECH, Component.literal(pick(r, "I will serve " + c.kingdom.said + " with all I have.",
               "I swear to keep " + c.kingdom.said + " fed, safe and fair.")), 90, 0);
            level.playSound(null, c.bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, 0.8F);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, v.getX(), v.getY() + v.getBbHeight() + 0.4, v.getZ(), 40, 0.4, 0.5, 0.4, 0.3);
            crowned(level, c.kingdom, v);
         } else if (c.crowned == null && c.stage == 0 && t >= 200L) {
            c.stage = 1;
            for (Villager g : c.guests) {
               if (g.isAlive()) {
                  Life.of(g).note(Life.PRAISED, "the feast", level.getGameTime());
                  Life.of(g).note(Life.ATE, "the feast", level.getGameTime());
               }
            }

            level.playSound(null, c.bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5F, 1.2F);
         }
      }
   }

   /** {@code v} crowned Sovereign of {@code k}: its court appointed, and the realm told. */
   static void crowned(ServerLevel level, Realm.Kingdom k, Villager v) {
      Court court = court(level, k).withCourt(v, null, null, level.getGameTime());
      put(level, court);
      HEIRS.remove(k);
      Realm.Settlement capital = capital(level, k);
      if (capital != null) {
         appoint(level, k, capital, v);
      }

      Life.of(v).note(Life.PRAISED, "the crowning", level.getGameTime());
      tell(level, v.blockPosition(), Component.literal(Names.of(v) + " is crowned Sovereign of " + k.said + "! Long live Sovereign " + Names.of(v) + "!")
         .withStyle(k.colour));
   }

   /** One of a court died: its office empty (the Sovereign's heir named: a grown child), and the realm told. */
   public static void died(ServerLevel level, Villager dead) {
      if (!on()) {
         return;
      }

      for (Court c : new ArrayList<>(Realm.saved(level).courts())) {
         UUID id = dead.getUUID();
         boolean sov = c.sovereign().map(id::equals).orElse(false);
         if (!sov && !c.hand().map(id::equals).orElse(false) && !c.commander().map(id::equals).orElse(false)) {
            continue;
         }

         Realm.Kingdom k = Realm.Kingdom.of(c.kingdom());
         put(level, c.without(id, Names.of(dead)));
         if (sov) {
            for (UUID child : Families.of(dead).children()) {
               if (level.getEntity(child) instanceof com.wildminds.folk.WildFolk v && v.isAlive() && !v.isBaby()) {
                  HEIRS.put(k, child);
                  break;
               }
            }

            tell(level, dead.blockPosition(), Component.literal("Sovereign " + Names.of(dead) + " of " + k.said + " is dead! The realm mourns.")
               .withStyle(ChatFormatting.DARK_GRAY));
            Realm.Settlement capital = capital(level, k);
            if (capital != null) {
               for (Villager v : people(level, capital.bell())) {
                  Life.of(v).note(Life.FRIEND_DIED, Names.of(dead), level.getGameTime());
               }
            }
         }
      }
   }

   /** {@code decree} ("feast" tonight at the capital's bell, "market" today in the capital, or "" none) for the day: told abroad. */
   public static void decree(ServerLevel level, Realm.Kingdom k, String decree) {
      long day = level.getOverworldClockTime() / 24000L;
      put(level, court(level, k).withDecree(day, decree));
      Realm.Settlement capital = capital(level, k);
      Villager sovereign = find(level, court(level, k).sovereign());
      if (capital == null || decree.isEmpty()) {
         return;
      }

      if (decree.equals("market")) {
         Market.DECREED.put(capital.bell(), day);
      }

      String said = decree.equals("feast") ? "a feast at the bell in " + capital.name() + " tonight!" : "a market day in " + capital.name() + " today!";
      tell(level, capital.bell(), Component.literal("By decree of Sovereign " + court(level, k).sovereignName() + ": " + said).withStyle(k.colour));
      if (sovereign != null) {
         Speech.force(sovereign, Net.SHOUT, Component.literal(pick(level.getRandom(), "Hear me! " + cap(said), "By my decree: " + said)), 80, 0);
      }
   }

   static String cap(String s) {
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }

   /** The players near {@code at} told {@code what} in chat. */
   static void tell(ServerLevel level, BlockPos at, Component what) {
      for (ServerPlayer p : level.players()) {
         if (p.blockPosition().closerThan(at, 128.0)) {
            p.sendSystemMessage(what);
         }
      }
   }

   // ---- knights

   /**
    * {@code p} asks the Sovereign {@code v} to knight them: done (and told abroad) if they stand well with it (or are the
    * village's hero); else it tells them to serve the realm first. Its answer.
    */
   static String knight(ServerLevel level, Villager v, ServerPlayer p, Realm.Kingdom k) {
      String name = p.getName().getString();
      if (knighted(level, k, p)) {
         return "You already are one, Ser " + name + ". " + k.said + " is proud of you.";
      }

      if (v.getPlayerReputation(p) < Config.get.villages.knightStanding && !p.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
         return pick(v.getRandom(), "Serve the realm first, " + name + ". Help our people, and ask me again.",
            "A knighthood is earned, " + name + ". Do " + k.said + " some good, and we'll speak of it.");
      }

      put(level, court(level, k).withKnight(p));
      v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
      level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
      level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.6, p.getZ(), 30, 0.4, 0.4, 0.4, 0.3);
      // (told abroad once the Sovereign has said it)
      LATER.add(new Later(level, v.blockPosition(), level.getGameTime() + 30L, Component.literal("Sovereign " + Names.of(v) + " knights " + name + ": Ser "
         + name + ", Knight of " + k.said + "!").withStyle(k.colour)));
      return "Kneel, " + name + "... Rise, Ser " + name + ", Knight of " + k.said + "!";
   }

   /** What a knight of {@code v}'s kingdom pays, of the price (a tenth off); 1 for anyone else. */
   public static double discount(Villager v, Player p) {
      if (!on() || !(v.level() instanceof ServerLevel level)) {
         return 1.0;
      }

      Realm.Settlement s = Realm.of(level, v);
      return s != null && knighted(level, s.realm(), p) ? 0.9 : 1.0;
   }

   // ---- telling of it

   /** What {@code v} says asked who rules, or asked to knight them; null if not asked. */
   public static @Nullable String heard(ServerLevel level, Villager v, ServerPlayer p, String norm) {
      if (!on()) {
         return null;
      }

      String padded = " " + norm + " ";
      Realm.Settlement s = Realm.of(level, v);
      if (s == null) {
         return null;
      }

      Realm.Kingdom k = s.realm();
      Court court = court(level, k);
      boolean sovereign = court.sovereign().map(v.getUUID()::equals).orElse(false);
      if (Realm.has(padded, "knight me", "make me a knight", "may i serve", "i wish to serve", "can i be a knight", "i want to be a knight",
         "will you knight me", "let me serve", "may i be knighted")) {
         if (sovereign) {
            return knight(level, v, p, k);
         }

         return court.sovereign().isPresent() ? "Only the Sovereign can knight you. " + court.sovereignName() + " holds court in "
            + (capital(level, k) != null ? capital(level, k).name() : "the capital") + "." : "There's no Sovereign to knight you, not now.";
      }

      if (Realm.has(padded, "who rules", "who is the king", "who is the queen", "whos the king", "whos the queen", "who is the sovereign",
         "whos the sovereign", "who is the ruler", "who is in charge", "whos in charge", "who is the monarch", "who leads you", "who rules here")) {
         if (sovereign) {
            return pick(v.getRandom(), "I do! " + Names.of(v) + ", Sovereign of " + k.said + ".", "You're looking at them. Sovereign of " + k.said + ", at your service.");
         }

         return ruler(level, k);
      }

      return null;
   }

   /** Who rules {@code k}, said. */
   public static String ruler(ServerLevel level, Realm.Kingdom k) {
      Court court = court(level, k);
      Realm.Settlement capital = capital(level, k);
      if (court.sovereign().isEmpty()) {
         return court.fallen().isEmpty() ? "No one, yet. " + k.said + " has never had a Sovereign." : "The throne stands empty since Sovereign "
            + court.fallen() + " died. The people will choose soon.";
      }

      return "Sovereign " + court.sovereignName() + " rules " + k.said + (capital != null ? " from " + capital.name() : "") + "."
         + (court.handName().isEmpty() ? "" : " " + court.handName() + " is the Sovereign's Hand.");
   }

   /** "; Sovereign Hester", for the ledger, or "". */
   static String sovereignSaid(ServerLevel level, Realm.Kingdom k) {
      Court court = court(level, k);
      return court.sovereign().isEmpty() ? "" : "; Sovereign " + court.sovereignName();
   }

   /** The court of {@code k}, said ("Sovereign Hester; Hand Osric; Commander Greta; knights Ser Steve"), or "". */
   static String said(ServerLevel level, Realm.Kingdom k) {
      Court c = court(level, k);
      List<String> out = new ArrayList<>();
      if (c.sovereign().isPresent()) {
         out.add("Sovereign " + c.sovereignName());
      } else if (!c.fallen().isEmpty()) {
         out.add("the throne empty since " + c.fallen() + " died");
      }

      if (!c.handName().isEmpty()) {
         out.add("Hand " + c.handName());
      }

      if (!c.commanderName().isEmpty()) {
         out.add("Commander " + c.commanderName());
      }

      if (!c.knightNames().isEmpty()) {
         out.add("knights " + String.join(", ", c.knightNames().stream().map(n -> "Ser " + n).toList()));
      }

      return String.join("; ", out);
   }

   /** {@code v}'s office, if it holds one ("Sovereign of Aldermere", "Hand of the Sovereign", "Commander of Aldermere"); null if none. */
   public static @Nullable String office(ServerLevel level, Villager v) {
      if (!on()) {
         return null;
      }

      for (Court c : Realm.saved(level).courts()) {
         Realm.Kingdom k = Realm.Kingdom.of(c.kingdom());
         if (c.sovereign().map(v.getUUID()::equals).orElse(false)) {
            return "Sovereign of " + k.said;
         }

         if (c.hand().map(v.getUUID()::equals).orElse(false)) {
            return "Hand of the Sovereign";
         }

         if (c.commander().map(v.getUUID()::equals).orElse(false)) {
            return "Commander of " + k.said;
         }
      }

      return null;
   }

   /** For its persona: who rules, and its own office if it holds one. */
   static String persona(ServerLevel level, Realm.Kingdom k, Villager v) {
      String office = office(level, v);
      return (office != null ? "You are the " + office + ". " : "") + ruler(level, k);
   }

   /** What {@code v} is about at a ceremony ("Being crowned Sovereign of Aldermere!", "At the coronation", "At the feast"); null if none. */
   public static @Nullable String doing(Villager v) {
      for (Ceremony c : CEREMONIES) {
         if (c.crowned == v) {
            return "Being crowned Sovereign of " + c.kingdom.said + "!";
         }

         if (c.guests.contains(v)) {
            return c.crowned != null ? "At " + Names.of(c.crowned) + "'s coronation" : "At the Sovereign's feast";
         }
      }

      return null;
   }

   /** Whether {@code v} is at a ceremony (kept from its work). */
   public static boolean busy(Villager v) {
      for (Ceremony c : CEREMONIES) {
         if (c.crowned == v || c.guests.contains(v)) {
            return true;
         }
      }

      return false;
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }

   /** Tests: {@code k}'s court as if it had never been (no capital, no Sovereign, no knights). */
   public static void reset(ServerLevel level, Realm.Kingdom k) {
      put(level, Court.empty(k));
      HEIRS.remove(k);
   }

   /** Tests: {@code s} made its kingdom's capital (its court otherwise as it was). */
   public static void capital(ServerLevel level, Realm.Settlement s) {
      put(level, court(level, s.realm()).withCapital(s.id()));
   }

   /** Tests: forgets the ceremonies under way at {@code bell}. */
   public static void forget(BlockPos bell) {
      CEREMONIES.removeIf(c -> c.bell.equals(bell));
   }
}

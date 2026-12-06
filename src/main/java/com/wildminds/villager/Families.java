package com.wildminds.villager;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.fauna.FaunaMind;
import com.wildminds.fauna.Seeds;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.village.Market;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Families. Two grown villagers who are good friends, neither spoken for, start courting: they keep near each other, and
 * say sweet things. Courted a while, they marry at their village's bell: the village gathers round, the two say their
 * vows, the bell rings, and they share a family name from then on. A baby born to two villagers knows them as its parents
 * (and they, not yet wed, soon will be). Parents call their children home at dusk, and run to them when they are hurt
 * (and do not forget who hurt them). A villager widowed or orphaned grieves long. They talk of their families when asked.
 */
public final class Families {
   /** A villager's family: spouse (and name), whom it courts and how far, its parents, its children, its family name. */
   public record Family(Optional<UUID> spouse, String spouseName, Optional<UUID> courting, String courtingName, int courtship, List<UUID> parents,
      List<String> parentNames, List<UUID> children, List<String> childNames, String surname) {
      public static final Family NONE = new Family(Optional.empty(), "", Optional.empty(), "", 0, List.of(), List.of(), List.of(), List.of(), "");
      public static final Codec<Family> CODEC = RecordCodecBuilder.create(i -> i.group(
         UUIDUtil.CODEC.optionalFieldOf("spouse").forGetter(Family::spouse),
         Codec.STRING.optionalFieldOf("spouse_name", "").forGetter(Family::spouseName),
         UUIDUtil.CODEC.optionalFieldOf("courting").forGetter(Family::courting),
         Codec.STRING.optionalFieldOf("courting_name", "").forGetter(Family::courtingName),
         Codec.INT.optionalFieldOf("courtship", 0).forGetter(Family::courtship),
         UUIDUtil.CODEC.listOf().optionalFieldOf("parents", List.of()).forGetter(Family::parents),
         Codec.STRING.listOf().optionalFieldOf("parent_names", List.of()).forGetter(Family::parentNames),
         UUIDUtil.CODEC.listOf().optionalFieldOf("children", List.of()).forGetter(Family::children),
         Codec.STRING.listOf().optionalFieldOf("child_names", List.of()).forGetter(Family::childNames),
         Codec.STRING.optionalFieldOf("surname", "").forGetter(Family::surname)
      ).apply(i, Family::new));

      public Family withSpouse(@Nullable Villager s) {
         return new Family(s == null ? Optional.empty() : Optional.of(s.getUUID()), s == null ? "" : Names.of(s), Optional.empty(), "", 0, this.parents,
            this.parentNames, this.children, this.childNames, this.surname);
      }

      public Family withCourting(@Nullable Villager c, int courtship) {
         return new Family(this.spouse, this.spouseName, c == null ? Optional.empty() : Optional.of(c.getUUID()), c == null ? "" : Names.of(c), courtship,
            this.parents, this.parentNames, this.children, this.childNames, this.surname);
      }

      public Family withParents(List<UUID> ids, List<String> names) {
         return new Family(this.spouse, this.spouseName, this.courting, this.courtingName, this.courtship, ids, names, this.children, this.childNames,
            this.surname);
      }

      public Family withChild(Villager c) {
         List<UUID> ids = new ArrayList<>(this.children);
         List<String> names = new ArrayList<>(this.childNames);
         if (!ids.contains(c.getUUID())) {
            ids.add(c.getUUID());
            names.add(Names.of(c));
         }

         return new Family(this.spouse, this.spouseName, this.courting, this.courtingName, this.courtship, this.parents, this.parentNames, ids, names,
            this.surname);
      }

      public Family withSurname(String s) {
         return new Family(this.spouse, this.spouseName, this.courting, this.courtingName, this.courtship, this.parents, this.parentNames, this.children,
            this.childNames, s);
      }
   }

   public static final AttachmentType<Family> FAMILY = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "family"),
      b -> b.persistent(Family.CODEC));
   /** How good friends two must be to court; how long courting (near each other) before they wed (ticks). */
   public static final float FRIENDS = 0.45F;
   public static final int WED = 4800;
   static final int EVERY = 40;
   static final String[] SURNAMES = {
      "Ashford", "Brook", "Thatcher", "Miller", "Fairweather", "Oakes", "Hollow", "Marsh", "Underhill", "Hayward", "Greenleaf", "Stone", "Barley",
      "Fletcher", "Cotter", "Ploughman", "Weaver", "Rowe", "Heath", "Wilde", "Larkin", "Tanner", "Cooper", "Mossbank", "Fernsby", "Hartwell",
      "Penrose", "Quarry", "Rushford", "Sallow", "Tillman", "Applewood", "Bramble", "Copperfield", "Dunmore", "Elmstead", "Foxley", "Gladwin",
      "Holloway", "Kettle", "Lindqvist", "Meadows"
   };
   /** Weddings under way, by bride or groom (the first of the two): their bell, when it began, and who gathered. */
   private static final Map<Villager, Wedding> WEDDINGS = new WeakHashMap<>();
   /** The day each child was last called home. */
   private static final Map<Villager, Long> CALLED = new WeakHashMap<>();

   static final class Wedding {
      final Villager a;
      final Villager b;
      final @Nullable BlockPos bell;
      final long began;
      final List<Villager> guests = new ArrayList<>();
      int stage;

      Wedding(Villager a, Villager b, @Nullable BlockPos bell, long began) {
         this.a = a;
         this.b = b;
         this.bell = bell;
         this.began = began;
      }
   }

   private Families() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(FAMILY);
   }

   public static boolean on() {
      return Config.get.people() && Config.get.villagers.families;
   }

   public static Family of(Villager v) {
      return v.getAttachedOrElse(FAMILY, Family.NONE);
   }

   static void set(Villager v, Family f) {
      v.setAttached(FAMILY, f);
   }

   /** {@code v}'s family name: its family's, or the one it was born to (drawn from its id). */
   public static String surname(Villager v) {
      String s = of(v).surname();
      return s.isEmpty() ? SURNAMES[Seeds.mix(v.getUUID(), 0x7375726EL) % SURNAMES.length] : s;
   }

   /** {@code v}'s whole name ("Hester Ashford"). */
   public static String full(Villager v) {
      return Names.of(v) + " " + surname(v);
   }

   static @Nullable Villager find(ServerLevel level, Optional<UUID> id) {
      return id.isPresent() && level.getEntity(id.get()) instanceof com.wildminds.folk.WildFolk v && v.isAlive() ? v : null;
   }

   // ---- once every two seconds: courting, weddings, children called home

   public static void tick(MinecraftServer server) {
      if (!on() || server.getTickCount() % EVERY != 0) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         for (Villager v : level.getEntities(com.wildminds.folk.Folk.WILD_FOLK, Villager::isAlive)) {
            if (v.isBaby()) {
               callHome(level, v);
            } else if (of(v).spouse().isEmpty() && !WEDDINGS.containsKey(v)) {
               court(level, v);
            }
         }
      }

      weddings(server);
   }

   /** How good friends {@code a} thinks it and {@code b} are (0 strangers, 1 the best of friends). */
   static float fondness(Villager a, Villager b) {
      var r = People.mind(a).knowledge().get(b.getUUID());
      return r == null ? 0.0F : r.familiarity();
   }

   static boolean free(Villager v) {
      return !v.isBaby() && of(v).spouse().isEmpty() && !WEDDINGS.containsKey(v) && !wedding(v);
   }

   /** {@code v}, unwed: courting the friend it courts (near it a while, they wed), or finding one to court. */
   static void court(ServerLevel level, Villager v) {
      Family f = of(v);
      Villager c = find(level, f.courting());
      if (c != null && (!free(c) || !of(c).courting().map(v.getUUID()::equals).orElse(false))) {
         // (spoken for by another meanwhile)
         set(v, f.withCourting(null, 0));
         c = null;
      }

      if (c == null) {
         // a good friend, not spoken for, who thinks as well of it
         for (Villager o : com.wildminds.folk.Folk.near(level, v.getBoundingBox().inflate(8.0, 3.0, 8.0), o -> o != v && o.isAlive() && free(o))) {
            if (of(o).courting().isEmpty() && fondness(v, o) >= FRIENDS && fondness(o, v) >= FRIENDS && !related(v, o)) {
               set(v, f.withCourting(o, 0));
               set(o, of(o).withCourting(v, 0));
               Speech.say(v, Net.SPEECH, Component.literal(pick(v.getRandom(), Names.of(o) + ", would you walk with me a while?",
                  "You know, " + Names.of(o) + ", I always like seeing you.")), 70);
               return;
            }
         }

         return;
      }

      if (c.distanceTo(v) > 8.0) {
         // (they keep near each other: off its work, it goes to find them)
         if (c.distanceTo(v) < 32.0 && !com.wildminds.job.Workshop.atBench(v) && !v.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.WORK)
            && Conversations.partnerOf(v) == null && v.getRandom().nextBoolean()) {
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(c, false), 0.5F, 2));
         }

         return;
      }

      int courtship = f.courtship() + EVERY;
      set(v, f.withCourting(c, courtship));
      RandomSource r = v.getRandom();
      if (r.nextInt(40) == 0 && !Speech.spokeWithin(v, 400)) {
         Speech.say(v, Net.SPEECH, Component.literal(pick(r, "You look well today, " + Names.of(c) + ".", "Shall we watch the sunset later?",
            "I made you something. Well. I meant to.", "Your laugh, " + Names.of(c) + "... it's the best sound in the village.")), 70);
         level.sendParticles(ParticleTypes.HEART, v.getX(), v.getY() + v.getBbHeight() + 0.3, v.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
      }

      if (courtship >= WED && of(c).courtship() >= WED - EVERY * 2) {
         wed(level, v, c);
      }
   }

   /** Whether {@code a} and {@code b} are parent and child, or brothers and sisters. */
   static boolean related(Villager a, Villager b) {
      Family fa = of(a);
      Family fb = of(b);
      if (fa.parents().contains(b.getUUID()) || fb.parents().contains(a.getUUID())) {
         return true;
      }

      for (UUID p : fa.parents()) {
         if (fb.parents().contains(p)) {
            return true;
         }
      }

      return false;
   }

   /** {@code a} and {@code b} will wed: at their bell (with the village gathered), or where they stand if there is none. */
   static void wed(ServerLevel level, Villager a, Villager b) {
      if (WEDDINGS.containsKey(a) || WEDDINGS.containsKey(b)) {
         return;
      }

      BlockPos bell = Market.bell(level, a);
      Wedding w = new Wedding(a, b, bell, level.getGameTime());
      if (bell != null) {
         w.guests.addAll(com.wildminds.folk.Folk.near(level, new net.minecraft.world.phys.AABB(bell).inflate(32.0, 6.0, 32.0),
            o -> o != a && o != b && o.isAlive() && !o.isSleeping()));
      }

      WEDDINGS.put(a, w);
      String said = Names.of(a) + " and " + Names.of(b) + (bell != null ? " are getting married at the bell!" : " are getting married!");
      for (ServerPlayer p : level.players()) {
         if (p.distanceTo(a) < 64.0) {
            p.sendSystemMessage(Component.literal(said).withStyle(ChatFormatting.LIGHT_PURPLE));
         }
      }

      Speech.force(a, Net.SHOUT, Component.literal(pick(a.getRandom(), "We're getting married!", "Everyone! To the bell! We're to be wed!")), 70, 0);
   }

   /** The weddings, each in turn: gathering, vows and the bell, then wed; and the guests sent off. */
   static void weddings(MinecraftServer server) {
      for (Iterator<Map.Entry<Villager, Wedding>> it = WEDDINGS.entrySet().iterator(); it.hasNext(); ) {
         Wedding w = it.next().getValue();
         if (!w.a.isAlive() || !w.b.isAlive() || !(w.a.level() instanceof ServerLevel level)) {
            it.remove();
            continue;
         }

         long t = level.getGameTime() - w.began;
         if (t > 1200L) {
            it.remove();
            continue;
         }

         // the two at the bell, facing each other; the guests round them
         Vec3 at = w.bell != null ? Vec3.atBottomCenterOf(w.bell) : w.a.position().add(w.b.position()).scale(0.5);
         stand(w.a, at.add(-1.0, 0.0, 1.5), w.b);
         stand(w.b, at.add(1.0, 0.0, 1.5), w.a);
         for (int i = 0; i < w.guests.size(); i++) {
            Villager g = w.guests.get(i);
            if (!g.isAlive()) {
               continue;
            }

            BlockPos spot = w.bell == null ? null : Market.spot(level, w.bell, Math.PI * 0.6 + i * Math.PI * 1.8 / Math.max(5, w.guests.size()));
            if (spot != null && g.position().distanceTo(Vec3.atBottomCenterOf(spot)) > 1.5) {
               g.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(spot, 0.55F, 0));
            }

            g.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(w.a, true));
            if (w.stage == 2 && g.getRandom().nextInt(6) == 0 && !Speech.spokeWithin(g, 100)) {
               Speech.say(g, Net.SPEECH, Component.literal(pick(g.getRandom(), "Congratulations!", "To the happy couple!", "Hooray!",
                  "I knew it! I always knew it!", "*sniff* It's so lovely...")), 60);
            }
         }

         RandomSource r = w.a.getRandom();
         if (w.stage == 0 && (t >= 300L || w.bell == null && t >= 100L)) {
            w.stage = 1;
            Speech.force(w.a, Net.SPEECH, Component.literal(pick(r, "I'll be yours always, " + Names.of(w.b) + ".", "Through every harvest and every winter, "
               + Names.of(w.b) + ". I promise.")), 80, 0);
         } else if (w.stage == 1 && t >= 380L) {
            w.stage = 2;
            Speech.force(w.b, Net.SPEECH, Component.literal(pick(r, "And I yours, " + Names.of(w.a) + ".", "I promise too. Always.")), 80, 0);
            BlockPos ring = w.bell != null ? w.bell : w.a.blockPosition();
            level.playSound(null, ring, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, 1.0F);
            level.sendParticles(ParticleTypes.HEART, at.x, at.y + 2.2, at.z, 16, 1.2, 0.5, 1.2, 0.0);
            married(level, w.a, w.b);
         } else if (w.stage == 2 && t >= 600L) {
            it.remove();
         }
      }
   }

   static void stand(Villager v, Vec3 at, Villager facing) {
      if (v.position().distanceTo(at) > 1.2) {
         v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(at, 0.55F, 0));
      } else {
         v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
         v.getNavigation().stop();
      }

      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(facing, true));
   }

   /** {@code a} and {@code b} wed: each the other's, one family name between them (the elder's... the first's). */
   public static void married(ServerLevel level, Villager a, Villager b) {
      String surname = surname(a);
      set(a, of(a).withSpouse(b).withSurname(surname));
      set(b, of(b).withSpouse(a).withSurname(surname));
      long now = level.getGameTime();
      Life.of(a).note(Life.MARRIED, Names.of(b), now);
      Life.of(b).note(Life.MARRIED, Names.of(a), now);
      for (Villager[] pair : new Villager[][] {{a, b}, {b, a}}) {
         FaunaMind m = People.mind(pair[0]);
         m.knowledge().feel(m, pair[1], 0.0F, 0.0F);
         var r = m.knowledge().get(pair[1].getUUID());
         if (r != null) {
            r.befriend(0.3F);
         }
      }

      for (ServerPlayer p : level.players()) {
         if (p.distanceTo(a) < 64.0) {
            p.sendSystemMessage(Component.literal(Names.of(a) + " and " + Names.of(b) + " are married! They are the " + surname + "s now.")
               .withStyle(ChatFormatting.LIGHT_PURPLE));
         }
      }
   }

   /** Whether {@code v} is at a wedding (its own, or a guest). */
   public static boolean wedding(Villager v) {
      for (Wedding w : WEDDINGS.values()) {
         if (w.a == v || w.b == v || w.guests.contains(v)) {
            return true;
         }
      }

      return false;
   }

   // ---- children

   /**
    * A villager comes into the world: a baby just born to two villagers (the two of them at it, as the game has them breed)
    * knows them as its parents, and takes their name; they, not yet wed, are betrothed.
    */
   public static void born(ServerLevel level, Villager baby) {
      if (!on() || !baby.isBaby() || baby.hasAttached(FAMILY) || baby.tickCount > 5) {
         return;
      }

      Villager a = null;
      Villager b = null;
      for (Villager o : com.wildminds.folk.Folk.near(level, baby.getBoundingBox().inflate(6.0), o -> o != baby && o.isAlive() && !o.isBaby())) {
         var target = o.getBrain().getMemory(MemoryModuleType.BREED_TARGET);
         if (target.isPresent() && target.get() instanceof com.wildminds.folk.WildFolk partner) {
            a = o;
            b = partner;
            break;
         }
      }

      if (a == null || b == null) {
         return;
      }

      parents(level, baby, a, b);
   }

   /** {@code baby}'s parents are {@code a} and {@code b}: it takes their family name, they know it as theirs. */
   public static void parents(ServerLevel level, Villager baby, Villager a, Villager b) {
      String surname = surname(a);
      set(baby, Family.NONE.withParents(List.of(a.getUUID(), b.getUUID()), List.of(Names.of(a), Names.of(b))).withSurname(surname));
      set(a, of(a).withChild(baby));
      set(b, of(b).withChild(baby));
      Speech.force(a, Net.SPEECH, Component.literal(pick(a.getRandom(), "A little one! Welcome, " + Names.of(baby) + ".",
         "Look, " + Names.of(b) + "! Our own " + Names.of(baby) + "!")), 80, 0);
      level.sendParticles(ParticleTypes.HEART, baby.getX(), baby.getY() + 1.0, baby.getZ(), 6, 0.4, 0.3, 0.4, 0.0);
      // (not wed yet: betrothed, and soon wed)
      if (free(a) && free(b) && of(a).courting().map(b.getUUID()::equals).orElse(true) && of(b).courting().map(a.getUUID()::equals).orElse(true)) {
         set(a, of(a).withCourting(b, WED - 400));
         set(b, of(b).withCourting(a, WED - 400));
      }
   }

   /** A child, at dusk, far from its parents: called home, and it goes (once a day). */
   static void callHome(ServerLevel level, Villager child) {
      Family f = of(child);
      if (f.parents().isEmpty()) {
         return;
      }

      long time = level.getOverworldClockTime() % 24000L;
      long day = level.getOverworldClockTime() / 24000L;
      if (time < 11500L || time > 12600L || CALLED.getOrDefault(child, -1L) == day) {
         return;
      }

      for (UUID id : f.parents()) {
         if (level.getEntity(id) instanceof com.wildminds.folk.WildFolk parent && parent.isAlive() && parent.distanceTo(child) < 64.0 && parent.distanceTo(child) > 6.0) {
            CALLED.put(child, day);
            Speech.force(parent, Net.SHOUT, Component.literal(pick(parent.getRandom(), Names.of(child) + "! Time to come home!",
               Names.of(child) + "! Supper! Home now!", Names.of(child) + "! It's getting dark!")), 70, 0);
            Speech.say(child, Net.SPEECH, Component.literal(pick(child.getRandom(), "Coming!", "Aww, five more minutes...", "Coming, coming!")), 60);
            child.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(parent, false), 0.6F, 2));
            return;
         }
      }
   }

   /** A child hurt: its parents near run to it, and do not forget who did it. */
   public static void hurt(LivingEntity hurt, DamageSource source) {
      if (!on() || !(hurt instanceof com.wildminds.folk.WildFolk child) || !child.isBaby() || !(child.level() instanceof ServerLevel level)) {
         return;
      }

      LivingEntity by = source.getEntity() instanceof LivingEntity e ? e : null;
      for (UUID id : of(child).parents()) {
         if (level.getEntity(id) instanceof com.wildminds.folk.WildFolk parent && parent.isAlive() && parent.distanceTo(child) < 32.0) {
            if (!Speech.spokeWithin(parent, 60)) {
               Speech.force(parent, Net.SHOUT, Component.literal(pick(parent.getRandom(), Names.of(child) + "! Are you alright?!", "Get away from my "
                  + Names.of(child) + "!", Names.of(child) + "!")), 70, 0);
            }

            parent.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(child, false), 0.7F, 1));
            if (by != null && by != parent) {
               FaunaMind m = People.mind(parent);
               m.knowledge().feel(m, by, 0.3F, 0.6F);
               if (by instanceof Player p) {
                  parent.getGossips().add(p.getUUID(), net.minecraft.world.entity.ai.gossip.GossipType.MINOR_NEGATIVE, 20);
               }
            }
         }
      }
   }

   /** One of a family died: its spouse widowed (and long grieving), its children and parents grieving too. */
   public static void died(ServerLevel level, Villager dead) {
      if (!on()) {
         return;
      }

      Family f = of(dead);
      long now = level.getGameTime();
      Villager spouse = find(level, f.spouse());
      if (spouse != null) {
         Life.of(spouse).note(Life.SPOUSE_DIED, Names.of(dead), now);
         set(spouse, of(spouse).withSpouse(null));
         Speech.force(spouse, Net.SHOUT, Component.literal(pick(spouse.getRandom(), "No... " + Names.of(dead) + "! NO!", Names.of(dead) + "...")), 100, 0);
      }

      List<UUID> kin = new ArrayList<>(f.children());
      kin.addAll(f.parents());
      for (UUID id : kin) {
         if (level.getEntity(id) instanceof com.wildminds.folk.WildFolk v && v.isAlive()) {
            Life.of(v).note(Life.SPOUSE_DIED, Names.of(dead), now);
         }
      }
   }

   // ---- telling of it

   /** What {@code v} is about, as family ("Getting married to Osric!", "At Hester and Osric's wedding", "Courting Osric"); null if nothing. */
   public static @Nullable String doing(Villager v) {
      for (Wedding w : WEDDINGS.values()) {
         if (w.a == v || w.b == v) {
            return "Getting married to " + Names.of(w.a == v ? w.b : w.a) + "!";
         }

         if (w.guests.contains(v)) {
            return "At " + Names.of(w.a) + " and " + Names.of(w.b) + "'s wedding";
         }
      }

      Family f = of(v);
      if (f.courting().isPresent() && v.level() instanceof ServerLevel level) {
         Villager c = find(level, f.courting());
         if (c != null && c.distanceTo(v) < 6.0) {
            return "Courting " + Names.of(c);
         }
      }

      return null;
   }

   /** Its family, said ("married to Osric; children Pip and Wren"), or "". */
   public static String said(Villager v) {
      Family f = of(v);
      List<String> out = new ArrayList<>();
      if (f.spouse().isPresent()) {
         out.add("married to " + f.spouseName());
      } else if (f.courting().isPresent()) {
         out.add("courting " + f.courtingName());
      }

      if (!f.childNames().isEmpty()) {
         out.add((f.childNames().size() == 1 ? "child " : "children ") + String.join(" and ", f.childNames()));
      }

      if (!f.parentNames().isEmpty()) {
         out.add("child of " + String.join(" and ", f.parentNames()));
      }

      return String.join("; ", out);
   }

   /** What {@code v} says when asked of its family in chat ("are you married?", "do you have children?"); null if not asked. */
   public static @Nullable String heard(Villager v, String norm) {
      if (!on()) {
         return null;
      }

      String padded = " " + norm + " ";
      Family f = of(v);
      RandomSource r = v.getRandom();
      if (has(padded, "are you married", "your wife", "your husband", "your spouse", "your partner", "who did you marry", "are you single",
         "do you have a wife", "do you have a husband", "who are you married to")) {
         if (f.spouse().isPresent()) {
            return pick(r, "I am! To " + f.spouseName() + ". We wed at the bell, the whole village came.", "Yes, " + f.spouseName() + " and I. Best day of my life.");
         }

         if (f.courting().isPresent()) {
            return pick(r, "Not yet... but " + f.courtingName() + " and I... well. You'll see.", "Ask me again soon. " + f.courtingName() + " and I are courting.");
         }

         return v.isBaby() ? "Ew! No!" : pick(r, "No, not me. Not yet, anyway.", "I haven't found the one. Do you know anyone?");
      }

      if (has(padded, "do you have kids", "do you have children", "any kids", "any children", "your kids", "your children", "how many kids",
         "how many children", "your son", "your daughter")) {
         if (f.childNames().isEmpty()) {
            return v.isBaby() ? "I'm a kid!" : pick(r, "No children, no.", "Not yet. One day, maybe.");
         }

         return pick(r, "I have " + (f.childNames().size() == 1 ? "one, " : f.childNames().size() + ": ") + String.join(" and ", f.childNames())
            + ". The light of my life.", "Yes! " + String.join(" and ", f.childNames()) + ". Have you seen them about?");
      }

      if (has(padded, "your parents", "your mum", "your mom", "your dad", "your mother", "your father", "who are your parents")) {
         return f.parentNames().isEmpty() ? pick(r, "I've been on my own as long as I remember.", "My parents? Long gone, I'm afraid.")
            : pick(r, String.join(" and ", f.parentNames()) + "! They're the best.", "My parents are " + String.join(" and ", f.parentNames()) + ".");
      }

      if (has(padded, "your surname", "your last name", "your family name", "your full name", "whats your whole name")) {
         return pick(r, "I'm " + full(v) + ".", full(v) + ", at your service.");
      }

      return null;
   }

   /** For its persona (the language model): its family, in a sentence or two; "" if none. */
   public static String persona(Villager v) {
      String said = said(v);
      return said.isEmpty() ? "Your family name is " + surname(v) + ". " : "Your family name is " + surname(v) + "; you are " + said + ". ";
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

   /** Tests: forgets the weddings under way. */
   public static void forget(Villager v) {
      WEDDINGS.remove(v);
   }
}

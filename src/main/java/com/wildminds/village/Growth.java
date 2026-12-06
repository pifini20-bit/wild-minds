package com.wildminds.village;

import com.finndog.moogs_structures.mixins.structures.TemplateAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.WildMinds;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Mood;
import com.wildminds.villager.Names;
import com.wildminds.villager.Voice;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jspecify.annotations.Nullable;

/**
 * Villages that grow, for their own reasons and by their own work.
 * <ul>
 * <li><b>Why.</b> A village builds when it has cause: newlyweds with no home of their own; work going begging (a
 * workstation nobody works at, nobody free to take it up, and no bed for anyone who would come); or no bed for someone
 * who lives there (a grown villager sleeping rough, a child growing up). Not while it is hungry, grieving or raided:
 * it has other things on its mind then. It asks itself at most once a day.</li>
 * <li><b>The vote.</b> Those gathered at the bell say aye or nay, each for their own reasons: the couple who would live
 * there, the carpenter who would build it and the lumberjack with timber to spare are for it; the hungry would sooner
 * be fed first; the rest as their mood takes them. The first of them gives the result.</li>
 * <li><b>The building.</b> A builder (the carpenter, else the mason, else one who would live there, else whoever is
 * handiest) builds a cottage on a clear, level spot near the bell, its door toward it, a block at a time (its footing
 * carried down to the ground by Moog's Structure Lib's pillar processor; its blocks read through the library's template
 * accessor), by day. Its wood and stone are real: the village's lumberjack and miner bring them, as they bring the
 * others theirs; with nobody to bring them (or after a long wait), the builder goes and fetches some itself; and a
 * player may hand it some. Neighbours with nothing else to do lend a hand, and it goes quicker for them.</li>
 * <li><b>Moving in.</b> A road is laid from the door to the bell ({@link Roads}: a way found round the buildings). The
 * newlyweds, or whoever had no bed, move in; for work going begging, a traveller comes from another settlement of the
 * kingdom to take it up. A house built for the village's own children to grow into leaves its beds for them.</li>
 * </ul>
 * What is being built, how far along, and for whom, is saved with the world.
 */
public final class Growth {
   /**
    * One village's house: where its bell and the house are, its style and turn, how far along, what stage, who builds;
    * why it is built, for whom, and (for work going begging) the trade wanted.
    */
   public record Project(BlockPos bell, BlockPos site, String style, int turns, int placed, String stage, Optional<UUID> builder, String why,
      List<UUID> movers, String trade, String piece) {
      static final Codec<Project> CODEC = RecordCodecBuilder.create(i -> i.group(
         BlockPos.CODEC.fieldOf("bell").forGetter(Project::bell),
         BlockPos.CODEC.fieldOf("site").forGetter(Project::site),
         Codec.STRING.fieldOf("style").forGetter(Project::style),
         Codec.INT.fieldOf("turns").forGetter(Project::turns),
         Codec.INT.fieldOf("placed").forGetter(Project::placed),
         Codec.STRING.fieldOf("stage").forGetter(Project::stage),
         UUIDUtil.CODEC.optionalFieldOf("builder").forGetter(Project::builder),
         Codec.STRING.optionalFieldOf("why", "work").forGetter(Project::why),
         UUIDUtil.CODEC.listOf().optionalFieldOf("movers", List.of()).forGetter(Project::movers),
         Codec.STRING.optionalFieldOf("trade", "").forGetter(Project::trade),
         Codec.STRING.optionalFieldOf("piece", "").forGetter(Project::piece)
      ).apply(i, Project::new));

      Project with(int placed, String stage, Optional<UUID> builder) {
         return new Project(this.bell, this.site, this.style, this.turns, placed, stage, builder, this.why, this.movers, this.trade, this.piece);
      }
   }

   /**
    * What a project builds: its template, its size, its doorstep (in the template: where it joins the street) and which way
    * its door looks out, its beds, and what it is called. A building of the library ({@link Library}), one of Wild Minds'
    * own workshops ("workshop:bakery"), or else the settler's cottage ("").
    */
   public record Piece(Identifier template, net.minecraft.core.Vec3i size, BlockPos door, net.minecraft.core.Direction front, int beds, String title,
      String trade) {
   }

   /** Wild Minds' own workshops, with their trades (a village lacking one may build it). */
   static final Map<String, String> WORKSHOPS = Map.of("bakery", "wildminds:baker", "carpentry", "wildminds:carpenter", "apiary", "wildminds:beekeeper",
      "miners_hut", "wildminds:miner", "lumber_camp", "wildminds:lumberjack");
   static final Map<String, String> WORKSHOP_TITLES = Map.of("bakery", "bakery", "carpentry", "carpenter's workshop", "apiary", "apiary", "miners_hut",
      "miner's hut", "lumber_camp", "lumber camp");

   /** The piece called {@code name} in {@code style} (the settler's cottage if there is no such piece in it). */
   public static Piece piece(ServerLevel level, String style, String name) {
      if (name.startsWith("workshop:")) {
         String house = name.substring("workshop:".length());
         if (WORKSHOPS.containsKey(house)) {
            Identifier id = Identifier.fromNamespaceAndPath("wildminds", "village/" + style + "/" + house);
            return new Piece(id, size(level, id), new BlockPos(0, 0, 4), net.minecraft.core.Direction.WEST, 1, WORKSHOP_TITLES.get(house),
               WORKSHOPS.get(house));
         }
      } else if (!name.isEmpty()) {
         Library.Entry e = Library.byName(name);
         if (e != null && e.styles().contains(style)) {
            return new Piece(e.template(style), new net.minecraft.core.Vec3i(e.size()[0], e.size()[1], e.size()[2]), e.door(), e.front(), e.beds(), e.title(),
               e.trade());
         }
      }

      Identifier id = Identifier.fromNamespaceAndPath("wildminds", "village/" + style + "/settler");
      return new Piece(id, size(level, id), new BlockPos(0, 0, 4), net.minecraft.core.Direction.WEST, 1, "house", "");
   }

   static Piece piece(ServerLevel level, Project p) {
      return piece(level, p.style(), p.piece());
   }

   static net.minecraft.core.Vec3i size(ServerLevel level, Identifier id) {
      return level.getStructureManager().get(id).map(StructureTemplate::getSize).orElse(new net.minecraft.core.Vec3i(9, 8, 9));
   }

   /** Half its width (the larger way): how far from its middle it reaches. */
   static int half(Piece pc) {
      return Math.max(pc.size().getX(), pc.size().getZ()) / 2;
   }

   /** How it is placed: turned, about its middle. */
   static StructurePlaceSettings placing(Piece pc, int turns) {
      return new StructurePlaceSettings().setRotation(Rotation.values()[turns & 3]).setRotationPivot(new BlockPos(pc.size().getX() / 2, 0,
         pc.size().getZ() / 2));
   }

   /** Where its template's corner goes, for {@code site} its middle. */
   static BlockPos origin(Piece pc, BlockPos site) {
      return site.offset(-pc.size().getX() / 2, 0, -pc.size().getZ() / 2);
   }

   /** Why a village would build, and for whom (those who would move in), and for work going begging, its workstation's kind. */
   public record Need(String why, @Nullable Holder<PoiType> site, List<Villager> movers, String piece) {
      Need(String why, @Nullable Holder<PoiType> site, List<Villager> movers) {
         this(why, site, movers, "");
      }

      /** The trade wanted ("librarian"), for work going begging or a workshop for a trade it lacks; "" otherwise. */
      public String trade() {
         if (this.site != null) {
            return BuiltInRegistries.VILLAGER_PROFESSION.listElements().filter(p -> !p.is(VillagerProfession.NONE) && p.value().heldJobSite().test(this.site))
               .findFirst().map(p -> p.key().identifier().getPath().replace('_', ' ')).orElse("");
         }

         String t = this.piece.startsWith("workshop:") ? WORKSHOPS.getOrDefault(this.piece.substring("workshop:".length()), "")
            : Library.byName(this.piece) != null ? Library.byName(this.piece).trade() : "";
         return t.isEmpty() ? "" : t.substring(t.indexOf(':') + 1).replace('_', ' ');
      }

      /** What it would build, called ("bakery", "tavern"), if it is set already. */
      String title() {
         if (this.piece.startsWith("workshop:")) {
            return WORKSHOP_TITLES.getOrDefault(this.piece.substring("workshop:".length()), "workshop");
         }

         Library.Entry e = Library.byName(this.piece);
         return e == null ? "house" : e.title();
      }
   }

   /**
    * Why: newlyweds with no home of their own; work going begging; someone without a bed; a trade the village has
    * nobody of (its workshop); a town's buildings, once it is a town; a hall for its Sovereign, once it is the capital.
    */
   public static final String WED = "newlyweds";
   public static final String WORK = "work";
   public static final String CROWDED = "crowded";
   public static final String TRADE = "trade";
   public static final String CIVIC = "civic";
   public static final String HALL = "hall";
   /** A family moves out to found a farm in the settlement's land (the realm's pyramid: farms feed villages). */
   public static final String FARM = "farm";
   /** What each role of a settlement's building wants it to be first (a village builds a shrine; a city, a temple). */
   static final Map<String, String> ROLE_RANK = Map.ofEntries(Map.entry("shrine", "village"), Map.entry("inn", "town"), Map.entry("market", "town"),
      Map.entry("guildhall", "town"), Map.entry("tower", "town"), Map.entry("observatory", "town"), Map.entry("bathhouse", "town"),
      Map.entry("gatehouse", "town"), Map.entry("temple", "city"), Map.entry("manor", "city"), Map.entry("keep", "city"));

   /** What a world's villages are building, and when each last voted (game day). */
   public record Saved(List<Project> projects, Map<String, Long> voted, Map<String, List<String>> built) {
      static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Project.CODEC.listOf().optionalFieldOf("projects", List.of()).forGetter(Saved::projects),
         Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("voted", Map.of()).forGetter(Saved::voted),
         Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("built", Map.of()).forGetter(Saved::built)
      ).apply(i, Saved::new));
   }

   public static final AttachmentType<Saved> GROWTH = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "village_growth"),
      b -> b.persistent(Saved.CODEC));
   public static final String BUILD = "build";
   public static final String PATH = "path";
   public static final String ARRIVE = "arrive";
   /** How near the bell a village's villagers, beds and workstations are counted. */
   static final double VILLAGE = 48.0;
   /** A vote under way: who votes, in turn, and how they have voted. */
   private static final Map<BlockPos, Vote> VOTES = new HashMap<>();
   /** The blocks of each house being built, in the order they are placed (made again after a world is loaded). */
   private static final Map<BlockPos, List<StructureTemplate.StructureBlockInfo>> PLANS = new HashMap<>();
   private static final Map<Villager, Project> BUILDERS = new WeakHashMap<>();

   static final class Vote {
      final List<Villager> voters;
      final Need need;
      int next;
      int aye;
      long at;

      Vote(List<Villager> voters, Need need, long at) {
         this.voters = voters;
         this.need = need;
         this.at = at;
      }
   }

   private Growth() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(GROWTH);
   }

   static Saved saved(ServerLevel level) {
      Saved s = level.getAttached(GROWTH);
      return s == null ? new Saved(List.of(), Map.of(), Map.of()) : s;
   }

   static void save(ServerLevel level, List<Project> projects, Map<String, Long> voted) {
      level.setAttached(GROWTH, new Saved(List.copyOf(projects), Map.copyOf(voted), saved(level).built()));
   }

   /** What the village at {@code bell} has built (its pieces' names). */
   static List<String> built(ServerLevel level, BlockPos bell) {
      return saved(level).built().getOrDefault(bell.toShortString(), List.of());
   }

   /** The village at {@code bell} has built {@code piece}. */
   static void built(ServerLevel level, BlockPos bell, String piece) {
      Saved s = saved(level);
      Map<String, List<String>> built = new HashMap<>(s.built());
      List<String> here = new ArrayList<>(built.getOrDefault(bell.toShortString(), List.of()));
      here.add(piece);
      built.put(bell.toShortString(), List.copyOf(here));
      level.setAttached(GROWTH, new Saved(s.projects(), s.voted(), Map.copyOf(built)));
   }

   // ---- each tick

   public static void tick(MinecraftServer server) {
      if (!Config.get.villages.growth) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         long now = level.getGameTime();
         votes(level, now);
         if (now % 4L == 0L) {
            build(level, now);
         }

         if (now % 200L == 0L) {
            look(level, now);
         }
      }
   }

   /** Every ten seconds: the bells of the villages about, and whether any needs a house (and is ready to vote on it). */
   static void look(ServerLevel level, long now) {
      Set<BlockPos> bells = new HashSet<>();
      for (Villager v : level.getEntities(com.wildminds.folk.Folk.WILD_FOLK, Villager::isAlive)) {
         v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos).ifPresent(bells::add);
      }

      Saved saved = saved(level);
      long day = level.getOverworldClockTime() / 24000L;
      for (BlockPos bell : bells) {
         if (ONLY != null && !ONLY.contains(bell)) {
            continue;
         }

         if (VOTES.containsKey(bell) || saved.projects().stream().anyMatch(p -> p.bell().equals(bell))
            || saved.voted().getOrDefault(bell.toShortString(), Long.MIN_VALUE) >= day) {
            continue;
         }

         Need need = need(level, bell);
         if (need == null) {
            continue;
         }

         // those gathered at the bell (three at least) vote
         List<Villager> voters = com.wildminds.folk.Folk.near(level, new net.minecraft.world.phys.AABB(bell).inflate(16.0),
            v -> v.isAlive() && !v.isBaby() && !v.isSleeping());
         if (voters.size() < 3) {
            continue;
         }

         // (a village hungry, grieving or raided has other things on its mind)
         if (troubled(level, bell) != null) {
            continue;
         }

         voters.sort(Comparator.comparingDouble(v -> v.distanceToSqr(bell.getX(), bell.getY(), bell.getZ())));
         VOTES.put(bell, new Vote(new ArrayList<>(voters.subList(0, Math.min(9, voters.size()))), need, now));
         Map<String, Long> voted = new HashMap<>(saved.voted());
         voted.put(bell.toShortString(), day);
         save(level, saved.projects(), voted);
      }
   }

   /**
    * Why the village at {@code bell} would build a house, if it would: newlyweds with no home of their own (and no two
    * beds to spare); work going begging (a workstation nobody works at, whose trade is not full, with nobody free to take
    * it up and no bed for anyone who would come); or someone without a bed, none to spare (a grown villager sleeping
    * rough, a child growing up). Null if it has no cause.
    */
   public static @Nullable Need need(ServerLevel level, BlockPos bell) {
      PoiManager pois = level.getPoiManager();
      int r = (int)VILLAGE;
      List<Villager> people = com.wildminds.folk.Folk.near(level, new net.minecraft.world.phys.AABB(bell).inflate(VILLAGE), Villager::isAlive);
      long spare = pois.getCountInRange(h -> h.is(PoiTypes.HOME), bell, r, PoiManager.Occupancy.HAS_SPACE);
      if (spare < 2 && com.wildminds.villager.Families.on()) {
         for (Villager v : people) {
            UUID wed = v.isBaby() ? null : com.wildminds.villager.Families.of(v).spouse().orElse(null);
            if (wed == null || v.getUUID().compareTo(wed) > 0) {
               continue;
            }

            Villager spouse = people.stream().filter(o -> o.getUUID().equals(wed)).findFirst().orElse(null);
            BlockPos a = spouse == null ? null : home(level, v);
            BlockPos b = spouse == null ? null : home(level, spouse);
            if (spouse != null && (a == null || b == null || a.distSqr(b) > 36.0)) {
               // (no home of their own: a bed each in their old homes, or none)
               return new Need(WED, null, List.of(v, spouse));
            }
         }
      }

      if (spare > 0) {
         // a bed to spare: someone may come by the game's own ways, or a child grow into it (and nobody wants for a home)
         return wants(level, bell, people);
      }

      boolean free = false;
      for (Villager v : people) {
         if (!v.isBaby() && v.getVillagerData().profession().is(VillagerProfession.NONE)) {
            free = true;
         }
      }

      if (!free) {
         Holder<PoiType> site = pois.findAll(h -> h.is(net.minecraft.tags.PoiTypeTags.ACQUIRABLE_JOB_SITE), p -> true, bell, r, PoiManager.Occupancy.HAS_SPACE)
            .map(pos -> pois.getType(pos).orElse(null))
            .filter(h -> h != null && room(level, bell, h))
            .findFirst().orElse(null);
         if (site != null) {
            return new Need(WORK, site, List.of());
         }
      }

      Villager rough = null;
      boolean child = false;
      for (Villager v : people) {
         if (home(level, v) != null) {
            continue;
         }

         if (v.isBaby()) {
            child = true;
         } else if (rough == null) {
            rough = v;
         }
      }

      return rough != null || child ? new Need(CROWDED, null, rough == null ? List.of() : List.of(rough)) : wants(level, bell, people);
   }

   /**
    * Nobody wanting for a home: what the village lacks as it grows. A workshop for a trade it has nobody of (and no
    * workstation for), once it has a few grown villagers; a hall for its Sovereign, once it is its kingdom's capital; a
    * town's buildings, once it is a town. Each the library (or Wild Minds' own workshops) has, and it has not built.
    */
   static @Nullable Need wants(ServerLevel level, BlockPos bell, List<Villager> near) {
      // (its own people: those who meet at its bell, or have no meeting place and live about it)
      List<Villager> people = near.stream().filter(v -> v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension())
         .map(g -> g.pos().equals(bell)).orElse(Math.abs(v.getX() - bell.getX()) <= 24.0 && Math.abs(v.getZ() - bell.getZ()) <= 24.0
            && Math.abs(v.getY() - bell.getY()) <= 4.0)).toList();
      List<Villager> grown = people.stream().filter(v -> !v.isBaby()).toList();
      if (grown.isEmpty()) {
         return null;
      }

      String style = style(grown.getFirst());
      List<String> built = built(level, bell);
      net.minecraft.util.RandomSource r = level.getRandom();
      Realm.Settlement here = Realm.on() ? Realm.at(level, bell) : null;
      if (here != null && Pyramid.on() && grown.size() >= 4 && Pyramid.farms(level, bell) < Pyramid.wanted(here.rank())) {
         // farms first: the foundation of all the rest (a family moves out to found one; else one comes to)
         Library.Entry farm = Library.pick(Library.of(Library.HOMESTEAD, style, e -> true), r);
         if (farm != null) {
            List<Villager> movers = grown.stream().filter(v -> v.getVillagerData().profession().is(VillagerProfession.NONE)
               || v.getVillagerData().profession().is(VillagerProfession.FARMER)).limit(2).toList();
            return new Need(FARM, null, movers, farm.name());
         }
      }

      if (grown.size() >= 5) {
         List<String> lacking = new ArrayList<>();
         for (String house : WORKSHOPS.keySet()) {
            if (lacks(level, bell, people, WORKSHOPS.get(house))) {
               lacking.add("workshop:" + house);
            }
         }

         for (Library.Entry e : Library.of(Library.WORKSHOP, style, e -> !e.trade().isEmpty())) {
            if (lacks(level, bell, people, e.trade()) && !built.contains(e.name())) {
               lacking.add(e.name());
            }
         }

         if (!lacking.isEmpty()) {
            lacking.sort(Comparator.naturalOrder());
            return new Need(TRADE, null, List.of(), lacking.get(r.nextInt(lacking.size())));
         }
      }

      Realm.Settlement town = Realm.on() ? Realm.at(level, bell) : null;
      if (town != null && Crown.on() && Crown.isCapital(level, town)) {
         Library.Entry hall = Library.pick(Library.of(Library.CAPITAL, style, e -> !built.contains(e.name())), r);
         if (hall != null) {
            return new Need(HALL, null, List.of(), hall.name());
         }
      }

      if (town != null && !town.rank().isEmpty() && !"hamlet".equals(town.rank())) {
         // what its rank wants built: a village a shrine; a town an inn, a market, a guildhall; a city a temple, a manor (a
         // role it has none of first)
         int rank = rankIndex(town.rank());
         java.util.Set<String> roles = new java.util.HashSet<>();
         for (String b : built) {
            Library.Entry e = Library.byName(b);
            if (e != null) {
               roles.add(e.role());
            }
         }

         List<Library.Entry> fits = Library.of(Library.TOWN, style, e -> !built.contains(e.name()) && rankIndex(ROLE_RANK.getOrDefault(e.role(), "town")) <= rank);
         List<Library.Entry> fresh = fits.stream().filter(e -> e.role().isEmpty() || !roles.contains(e.role())).toList();
         Library.Entry civic = Library.pick(fresh.isEmpty() ? fits : fresh, r);
         if (civic != null) {
            return new Need(CIVIC, null, List.of(), civic.name());
         }
      }

      return null;
   }

   static int rankIndex(String rank) {
      return java.util.Arrays.asList("hamlet", "village", "town", "city").indexOf(rank);
   }

   /** Whether the village at {@code bell} has nobody of {@code trade}, and no workstation of it (and has room for one). */
   static boolean lacks(ServerLevel level, BlockPos bell, List<Villager> people, String trade) {
      var key = net.minecraft.resources.ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.parse(trade));
      var job = BuiltInRegistries.VILLAGER_PROFESSION.get(key).orElse(null);
      if (job == null) {
         return false;
      }

      for (Villager v : people) {
         if (v.getVillagerData().profession().is(key)) {
            return false;
         }
      }

      return level.getPoiManager().getCountInRange(job.value().heldJobSite(), bell, (int)VILLAGE, PoiManager.Occupancy.ANY) == 0;
   }

   /** Where {@code v}'s bed is, if it has one. */
   static @Nullable BlockPos home(ServerLevel level, Villager v) {
      return v.getBrain().getMemory(MemoryModuleType.HOME).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos).orElse(null);
   }

   /** What troubles the village at {@code bell}, too much to think of building: "raid", "hungry", "grieving"; null if nothing. */
   public static @Nullable String troubled(ServerLevel level, BlockPos bell) {
      if (level.getRaidAt(bell) != null) {
         return "raid";
      }

      long now = level.getGameTime();
      int grown = 0;
      int hungry = 0;
      boolean grief = false;
      for (Villager v : com.wildminds.folk.Folk.near(level, new net.minecraft.world.phys.AABB(bell).inflate(VILLAGE), Villager::isAlive)) {
         com.wildminds.villager.Life life = com.wildminds.villager.Life.of(v);
         grief |= life.within(com.wildminds.villager.Life.FRIEND_DIED, 12000L, now) || life.within(com.wildminds.villager.Life.SPOUSE_DIED, 24000L, now);
         if (!v.isBaby()) {
            grown++;
            if (com.wildminds.villager.Meals.hungry(v)) {
               hungry++;
            }
         }
      }

      if (grown > 0 && hungry * 3 > grown) {
         return "hungry";
      }

      return grief ? "grieving" : null;
   }

   /** Whether a trade of {@code site}'s kind has room in the village at {@code bell} (under the job limit). */
   static boolean room(ServerLevel level, BlockPos bell, Holder<PoiType> site) {
      int limit = Config.get.jobs.limit;
      if (limit <= 0) {
         return true;
      }

      var trade = BuiltInRegistries.VILLAGER_PROFESSION.listElements().filter(p -> !p.is(VillagerProfession.NONE) && p.value().heldJobSite().test(site))
         .findFirst().orElse(null);
      if (trade == null) {
         return false;
      }

      long n = com.wildminds.folk.Folk.near(level, new net.minecraft.world.phys.AABB(bell).inflate(VILLAGE),
         v -> v.isAlive() && v.getVillagerData().profession().is(trade.key())).size();
      return n < limit;
   }

   // ---- the vote

   static void votes(ServerLevel level, long now) {
      for (Iterator<Map.Entry<BlockPos, Vote>> it = VOTES.entrySet().iterator(); it.hasNext(); ) {
         Map.Entry<BlockPos, Vote> e = it.next();
         BlockPos bell = e.getKey();
         Vote vote = e.getValue();
         if (now < vote.at || vote.voters.isEmpty() || vote.voters.getFirst().level() != level) {
            continue;
         }

         vote.at = now + 30L;
         if (vote.next == 0) {
            say(level, vote.voters.getFirst(), opening(vote.need), 120);
            vote.at = now + 70L;
            vote.next = 1;
            continue;
         }

         int i = vote.next - 1;
         if (i < vote.voters.size()) {
            Villager v = vote.voters.get(i);
            vote.next++;
            if (!v.isAlive()) {
               continue;
            }

            String[] said = new String[1];
            boolean yes = votes(v, vote.need, said);
            if (RIGGED != null) {
               yes = RIGGED;
               said[0] = null;
            }

            if (yes) {
               vote.aye++;
            }

            Speech.force(v, Net.SPEECH, Component.literal(said[0] != null ? said[0] : yes ? pick(v, "Aye!", "Aye, let's build it.", "Yes! More neighbours!")
               : pick(v, "Nay.", "Not this time.", "We've enough to do already.")), 60, 0);
            continue;
         }

         it.remove();
         Villager speaker = vote.voters.getFirst();
         boolean carried = vote.aye * 2 > vote.voters.size();
         RESULTS.put(bell, vote.aye + " to " + (vote.voters.size() - vote.aye));
         if (!carried) {
            say(level, speaker, vote.aye + " to " + (vote.voters.size() - vote.aye) + ". No house this time, then. We'll talk again tomorrow.", 120);
            continue;
         }

         String style = style(speaker);
         String piece = vote.need.piece();
         if (piece.isEmpty()) {
            // a home: of the library's (one with beds enough for a couple, for newlyweds), if it has any; else a cottage
            int beds = WED.equals(vote.need.why()) ? 2 : 1;
            List<Library.Entry> homes = Library.of(Library.HOME, style, h -> h.beds() >= beds);
            Library.Entry home = Library.pick(homes.isEmpty() ? Library.of(Library.HOME, style, h -> h.beds() >= 1) : homes, level.getRandom());
            piece = home == null ? "" : home.name();
         }

         Project p = FARM.equals(vote.need.why()) ? site(level, bell, style, piece, 26, 56) : site(level, bell, style, piece);
         if (p == null) {
            RESULTS.put(bell, RESULTS.get(bell) + ", no room");
            say(level, speaker, vote.aye + " to " + (vote.voters.size() - vote.aye) + ": we build! ...though where, I can't think. There's no room.", 120);
            continue;
         }

         String what = piece(level, style, piece).title();
         say(level, speaker, vote.aye + " to " + (vote.voters.size() - vote.aye) + ": it's decided. We build " + com.wildminds.job.Products.article(what) + " "
            + what + (WED.equals(vote.need.why()) && vote.need.movers().size() == 2 ? " for " + Names.of(vote.need.movers().get(0)) + " and "
            + Names.of(vote.need.movers().get(1)) : "") + "!", 120);
         p = new Project(p.bell(), p.site(), p.style(), p.turns(), 0, BUILD, Optional.empty(), vote.need.why(),
            vote.need.movers().stream().map(Villager::getUUID).toList(), vote.need.trade(), piece);
         List<Project> projects = new ArrayList<>(saved(level).projects());
         projects.add(p);
         save(level, projects, saved(level).voted());
         RESULTS.put(bell, RESULTS.get(bell) + ", building at " + p.site().toShortString() + " (" + projects.size() + " in all)");
      }
   }

   /** What the first of them says, calling the vote. */
   static String opening(Need need) {
      List<Villager> m = need.movers();
      if (WED.equals(need.why()) && m.size() == 2) {
         return "Neighbours! " + Names.of(m.get(0)) + " and " + Names.of(m.get(1)) + " are wed, and have no home of their own. Shall we build them one?";
      }

      if (CROWDED.equals(need.why())) {
         return "We're bursting at the seams" + (m.isEmpty() ? ", and the little ones will want beds of their own" : ": " + Names.of(m.getFirst())
            + " hasn't even a bed to call their own") + ". Shall we build another house?";
      }

      if (TRADE.equals(need.why())) {
         String trade = need.trade();
         return "Everyone! We've no " + trade + " in this village. Shall we build " + com.wildminds.job.Products.article(need.title()) + " " + need.title()
            + ", and send word for " + com.wildminds.job.Products.article(trade) + " " + trade + "?";
      }

      if (CIVIC.equals(need.why())) {
         return "Neighbours! We're a proper settlement now, and it wants " + com.wildminds.job.Products.article(need.title()) + " " + need.title()
            + ". Shall we build one?";
      }

      if (FARM.equals(need.why())) {
         return "Neighbours! There's not farms enough to feed us" + (m.isEmpty() ? "" : ", and " + Names.of(m.getFirst()) + (m.size() > 1 ? " and "
            + Names.of(m.get(1)) : "") + " would work the land") + ". Shall we build a homestead out in the fields?";
      }

      if (HALL.equals(need.why())) {
         return "Our Sovereign holds court in a cottage! Shall we build " + com.wildminds.job.Products.article(need.title()) + " " + need.title()
            + " worthy of the crown?";
      }

      String trade = need.trade();
      return "Everyone! There's work going begging here" + (trade.isEmpty() ? "" : " (we've no " + trade + ")")
         + ", and no bed for anyone who'd come to do it. Shall we build a house?";
   }

   /** How {@code v} votes, for its own reasons (and what it says, in {@code said}, if it has a reason to give). */
   static boolean votes(Villager v, Need need, String[] said) {
      Mood mood = Voice.mood(v);
      float aye = mood == Mood.CHEERFUL ? 0.9F : mood == Mood.CONTENT ? 0.75F : mood == Mood.CROSS || mood == Mood.GLUM ? 0.35F : 0.55F;
      String yes = null;
      String no = null;
      String job = v.getVillagerData().profession().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
      if (need.movers().contains(v)) {
         aye = 0.97F;
         yes = WED.equals(need.why()) ? pick(v, "Aye! A home of our own!", "Oh, aye. Please!") : pick(v, "Aye! A bed of my own at last.", "Aye, and gladly!");
      } else if (com.wildminds.villager.Meals.hungry(v)) {
         aye -= 0.3F;
         no = pick(v, "Nay. Feed us first, then build.", "With the shelves bare? Nay.");
      } else if (job.equals("carpenter") || job.equals("mason")) {
         aye += 0.15F;
         yes = pick(v, "Aye. I'll see it built.", "Aye, and I'll build it straight and true.");
      } else if (com.wildminds.job.Supplies.brings(v, com.wildminds.job.Supplies.Supply.WOOD)) {
         aye += 0.1F;
         yes = pick(v, "Aye, there's timber enough.", "Aye! I'll bring the wood.");
      } else if (com.wildminds.job.Supplies.brings(v, com.wildminds.job.Supplies.Supply.STONE)) {
         aye += 0.1F;
         yes = pick(v, "Aye. I'll find the stone.", "Aye, the quarry's not going anywhere.");
      } else if (CROWDED.equals(need.why()) && !com.wildminds.villager.Families.of(v).children().isEmpty()) {
         aye += 0.2F;
         yes = pick(v, "Aye! My little ones need room to grow.", "Aye, for the children.");
      } else if (WED.equals(need.why()) && !need.movers().isEmpty()) {
         aye += 0.1F;
         yes = pick(v, "Aye, for " + Names.of(need.movers().getFirst()) + "!", "Aye! Every couple needs a home.");
      } else if (HALL.equals(need.why()) && v.level() instanceof ServerLevel level && Crown.office(level, v) != null) {
         aye = 0.95F;
         yes = pick(v, "Aye, for the crown!", "Aye. The realm deserves it.");
      } else if (TRADE.equals(need.why())) {
         aye += 0.1F;
         yes = pick(v, "Aye! We could use " + com.wildminds.job.Products.article(need.trade()) + " " + need.trade() + ".", "Aye, high time.");
      } else if (CIVIC.equals(need.why())) {
         yes = pick(v, "Aye! A proper town needs " + com.wildminds.job.Products.article(need.title()) + " " + need.title() + ".", "Aye, let's do it right.");
      } else if (FARM.equals(need.why())) {
         aye += 0.2F;
         yes = pick(v, "Aye! No farms, no village.", "Aye, more bread on the table.", "Aye. The land wants working.");
      }

      boolean out = v.getRandom().nextFloat() < Math.min(0.97F, aye);
      said[0] = out ? yes : no;
      return out;
   }

   /** Starts a vote at {@code bell} now (tests, and /wildminds village vote). */
   public static boolean callVote(ServerLevel level, BlockPos bell) {
      Need need = need(level, bell);
      List<Villager> voters = com.wildminds.folk.Folk.near(level, new net.minecraft.world.phys.AABB(bell).inflate(16.0), v -> v.isAlive() && !v.isBaby());
      if (need == null || voters.size() < 3 || VOTES.containsKey(bell)) {
         return false;
      }

      voters.sort(Comparator.comparingDouble(v -> v.distanceToSqr(bell.getX(), bell.getY(), bell.getZ())));
      VOTES.put(bell, new Vote(new ArrayList<>(voters.subList(0, Math.min(9, voters.size()))), need, level.getGameTime()));
      return true;
   }

   /** The village's style, by the speaker's own kind (its biome). */
   static String style(Villager v) {
      Holder<VillagerType> type = v.getVillagerData().type();
      if (type.is(VillagerType.DESERT)) {
         return "desert";
      }

      if (type.is(VillagerType.SAVANNA)) {
         return "savanna";
      }

      if (type.is(VillagerType.SNOW)) {
         return "snowy";
      }

      return type.is(VillagerType.TAIGA) ? "taiga" : "plains";
   }

   // ---- where

   /** A clear, level spot near {@code bell} for {@code piece} (its door toward the bell), away from other buildings; null if none. */
   static @Nullable Project site(ServerLevel level, BlockPos bell, String style, String piece) {
      return site(level, bell, style, piece, 10, 28);
   }

   /** As above, {@code near} to {@code far} blocks out (and, with territories, in the settlement's own land). */
   static @Nullable Project site(ServerLevel level, BlockPos bell, String style, String piece, int near, int far) {
      Piece pc = piece(level, style, piece);
      int half = half(pc);
      List<BlockPos> tried = new ArrayList<>();
      Realm.Settlement owner = Realm.on() ? Realm.at(level, bell) : null;
      for (int r = Math.max(near, half + 6); r <= far + half; r += 3) {
         for (int a = 0; a < 16; a++) {
            double t = Math.PI * 2.0 * a / 16.0 + r;
            tried.add(new BlockPos(bell.getX() + (int)Math.round(Math.cos(t) * r), 0, bell.getZ() + (int)Math.round(Math.sin(t) * r)));
         }
      }

      for (BlockPos c : tried) {
         if (!level.isLoaded(c)) {
            continue;
         }

         if (owner != null && Land.on() && far > 28) {
            Realm.Settlement there = Land.at(level, new BlockPos(c.getX(), bell.getY(), c.getZ()));
            if (there == null || !there.id().equals(owner.id())) {
               continue;
            }
         }

         int ground = ground(level, c.getX(), c.getZ(), bell.getY());
         if (ground == Integer.MIN_VALUE || !clear(level, c.getX(), ground, c.getZ(), half, pc.size().getY())) {
            continue;
         }

         // turned so its door faces the bell
         double dx = bell.getX() - c.getX();
         double dz = bell.getZ() - c.getZ();
         net.minecraft.core.Direction want = Math.abs(dx) >= Math.abs(dz) ? (dx < 0 ? net.minecraft.core.Direction.WEST : net.minecraft.core.Direction.EAST)
            : (dz < 0 ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.SOUTH);
         int turns = 0;
         for (net.minecraft.core.Direction d = pc.front(); d != want && turns < 4; d = d.getClockWise()) {
            turns++;
         }

         return new Project(bell, new BlockPos(c.getX(), ground, c.getZ()), style, turns & 3, 0, BUILD, Optional.empty(), WORK, List.of(), "", piece);
      }

      return null;
   }

   /**
    * The ground at {@code x}, {@code z} near {@code near} (six blocks up or down): the top of the first firm block with room
    * above it, looking down from above; MIN_VALUE if there is none so near. (Not the world's highest block: under a cliff,
    * an overhang or another level of a big town, the ground is where the village is.)
    */
   static int ground(ServerLevel level, int x, int z, int near) {
      for (int y = near + 6; y >= near - 6; y--) {
         BlockPos at = new BlockPos(x, y, z);
         BlockState here = level.getBlockState(at);
         BlockState above = level.getBlockState(at.above());
         if (!here.getCollisionShape(level, at).isEmpty() && !here.is(BlockTags.LEAVES) && (above.isAir() || above.canBeReplaced()
            && above.getFluidState().isEmpty())) {
            return y;
         }
      }

      return Integer.MIN_VALUE;
   }

   /** Whether the square {@code half} each way about {@code x}, {@code z} is level enough, dry, empty above, and clear of other buildings. */
   static boolean clear(ServerLevel level, int x, int ground, int z, int half, int height) {
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int dx = -half; dx <= half; dx++) {
         for (int dz = -half; dz <= half; dz++) {
            int h = ground(level, x + dx, z + dz, ground);
            if (h == Integer.MIN_VALUE || h < ground - 2 || h > ground + 1) {
               return false;
            }

            BlockState top = level.getBlockState(m.set(x + dx, h, z + dz));
            if (!top.getFluidState().isEmpty() || top.is(BlockTags.LOGS) || top.is(BlockTags.PLANKS)) {
               return false;
            }

            for (int y = ground + 1; y <= ground + Math.max(8, height); y++) {
               BlockState s = level.getBlockState(m.set(x + dx, y, z + dz));
               if (!s.isAir() && !s.canBeReplaced() && !s.is(BlockTags.LEAVES)) {
                  return false;
               }
            }
         }
      }

      return level.getPoiManager().getCountInRange(h -> true, new BlockPos(x, ground, z), half + 4, PoiManager.Occupancy.ANY) == 0;
   }

   // ---- building

   /** The blocks of {@code p}'s house, where they go and in the order they are placed (its footing laid first). */
   static List<StructureTemplate.StructureBlockInfo> plan(ServerLevel level, Project p) {
      return PLANS.computeIfAbsent(p.site(), k -> {
         Piece pc = piece(level, p);
         StructureTemplate t = level.getStructureManager().get(pc.template()).orElse(null);
         if (t == null) {
            return List.of();
         }

         StructurePlaceSettings settings = placing(pc, p.turns());
         StructureProcessorList footing = level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST)
            .getValue(Identifier.fromNamespaceAndPath("wildminds", "footing"));
         if (footing != null) {
            footing.list().forEach(settings::addProcessor);
         }

         BlockPos origin = origin(pc, p.site());
         List<StructureTemplate.StructureBlockInfo> raw = ((TemplateAccessor)t).moogs_structures_getPalettes().getFirst().blocks();
         List<StructureTemplate.StructureBlockInfo> placed = new ArrayList<>(StructureTemplate.processBlockInfos(level, origin, origin, settings, raw));
         // the site cleared first; then footing, walls and roof, from the ground up, the outside of each course first;
         // the furniture inside last
         BlockPos c = p.site();
         placed.sort(Comparator.<StructureTemplate.StructureBlockInfo>comparingInt(b -> {
               if (b.state().isAir()) {
                  return 0;
               }

               int dy = b.pos().getY() - c.getY();
               int in = Math.max(2, Math.min(pc.size().getX(), pc.size().getZ()) / 2 - 2);
               boolean inside = dy >= 1 && dy <= 3 && Math.abs(b.pos().getX() - c.getX()) <= in && Math.abs(b.pos().getZ() - c.getZ()) <= in;
               return inside ? 2 : 1;
            })
            .thenComparingInt(b -> b.pos().getY()).thenComparingDouble(b -> -b.pos().distSqr(c)));
         // (turned as the house is: stairs, doors and beds face as they should)
         List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>();
         for (StructureTemplate.StructureBlockInfo b : placed) {
            BlockState st = b.state();
            if (st.is(Blocks.JIGSAW)) {
               // (a jigsaw is the block it stands in for: the doorstep, the floor where a villager came with it)
               st = finalState(level, b.nbt());
               if (st == null) {
                  continue;
               }
            }

            out.add(new StructureTemplate.StructureBlockInfo(b.pos(), st.rotate(Rotation.values()[p.turns() & 3]), st == b.state() ? b.nbt() : null));
         }

         if (WED.equals(p.why()) && pc.beds() < 2) {
            // (for a couple: a second bed, beside the first)
            out.addAll(secondBed(out));
         }

         return out;
      });
   }

   /** What a jigsaw block of a template becomes, by its "final_state" (air if it says none). */
   static @Nullable BlockState finalState(ServerLevel level, net.minecraft.nbt.@Nullable CompoundTag nbt) {
      String text = nbt == null ? "minecraft:air" : nbt.getStringOr("final_state", "minecraft:air");
      try {
         return net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), text, false).blockState();
      } catch (Exception e) {
         return Blocks.AIR.defaultBlockState();
      }
   }

   /** Whether {@code pos} is under the house's roof (indoors), by its plan. */
   static boolean roofed(Map<BlockPos, BlockState> at, BlockPos pos) {
      for (int k = 1; k <= 6; k++) {
         BlockState s = at.get(pos.above(k));
         if (s != null && !s.isAir()) {
            return true;
         }
      }

      return false;
   }

   /** A second bed beside the house's bed (head and foot), indoors, where there is floor and room for it; none if there is not. */
   static List<StructureTemplate.StructureBlockInfo> secondBed(List<StructureTemplate.StructureBlockInfo> plan) {
      Map<BlockPos, BlockState> at = new HashMap<>();
      for (StructureTemplate.StructureBlockInfo b : plan) {
         at.put(b.pos(), b.state());
      }

      for (StructureTemplate.StructureBlockInfo b : plan) {
         BlockState head = b.state();
         if (!head.is(BlockTags.BEDS) || head.getValue(net.minecraft.world.level.block.BedBlock.PART) != net.minecraft.world.level.block.state.properties.BedPart.HEAD) {
            continue;
         }

         net.minecraft.core.Direction facing = head.getValue(net.minecraft.world.level.block.BedBlock.FACING);
         BlockPos footAt = b.pos().relative(facing.getOpposite());
         BlockState foot = at.get(footAt);
         if (foot == null || !foot.is(BlockTags.BEDS)) {
            continue;
         }

         for (net.minecraft.core.Direction side : List.of(facing.getClockWise(), facing.getCounterClockWise())) {
            BlockPos h = b.pos().relative(side);
            BlockPos f = footAt.relative(side);
            BlockState hs = at.get(h);
            BlockState fs = at.get(f);
            BlockState hu = at.get(h.below());
            BlockState fu = at.get(f.below());
            if (hs != null && hs.isAir() && fs != null && fs.isAir() && hu != null && !hu.isAir() && fu != null && !fu.isAir() && roofed(at, h)
               && roofed(at, f)) {
               return List.of(new StructureTemplate.StructureBlockInfo(f, foot, null), new StructureTemplate.StructureBlockInfo(h, head, null));
            }
         }
      }

      return List.of();
   }

   static void build(ServerLevel level, long now) {
      Saved saved = saved(level);
      if (saved.projects().isEmpty()) {
         return;
      }

      List<Project> projects = new ArrayList<>(saved.projects());
      boolean changed = false;
      for (int i = 0; i < projects.size(); i++) {
         Project p = projects.get(i);
         if (!level.isLoaded(p.site())) {
            continue;
         }

         if (!level.getBlockState(p.bell()).is(Blocks.BELL)) {
            // (its bell gone: the village it was for is no more, or has moved its meeting place; it is let go)
            finished(p);
            RESULTS.put(p.bell(), RESULTS.getOrDefault(p.bell(), "") + ", let go (no bell)");
            projects.remove(i--);
            PLANS.remove(p.site());
            changed = true;
            continue;
         }

         Project q = switch (p.stage()) {
            case BUILD -> step(level, p, now);
            case PATH -> path(level, p);
            case ARRIVE -> arrive(level, p);
            default -> null;
         };
         if (q != p) {
            changed = true;
            if (q == null) {
               RESULTS.put(p.bell(), RESULTS.getOrDefault(p.bell(), "") + ", done (" + p.stage() + ")");
               projects.remove(i--);
               PLANS.remove(p.site());
            } else {
               projects.set(i, q);
            }
         }
      }

      if (changed) {
         save(level, projects, saved.voted());
      }
   }

   /** Sites whose trees were felled (not saved: felling again finds none). */
   private static final java.util.Set<BlockPos> CLEARED = java.util.concurrent.ConcurrentHashMap.newKeySet();

   /** The box {@code plan}'s blocks fill. */
   static net.minecraft.world.level.levelgen.structure.BoundingBox box(List<StructureTemplate.StructureBlockInfo> plan) {
      return net.minecraft.world.level.levelgen.structure.BoundingBox.encapsulatingPositions(plan.stream().map(StructureTemplate.StructureBlockInfo::pos)
         .toList()).orElseThrow();
   }

   /** How far towards the next block each house is (not saved), and what its builder is about, said (for its status). */
   private static final Map<BlockPos, Float> PACE = new HashMap<>();
   private static final Map<BlockPos, String> ABOUT = new HashMap<>();
   /** A builder gone to fetch wood or stone itself: which, till when, and where it went. */
   record Fetch(com.wildminds.job.Supplies.Supply supply, long until, BlockPos to) {
   }

   private static final Map<BlockPos, Fetch> FETCHING = new HashMap<>();
   /** Since when each house's builder has waited for its material to be brought, and which. */
   private static final Map<BlockPos, long[]> WAITING = new HashMap<>();
   /** Neighbours lending a hand at each house; and the house each helps at. */
   private static final Map<BlockPos, Set<Villager>> HELPERS = new HashMap<>();
   private static final Map<Villager, BlockPos> HELPING = new WeakHashMap<>();
   /** The beds of each house being built, kept for whom it is built for (nobody else takes them meanwhile). */
   private static final Map<BlockPos, Set<BlockPos>> HELD = new HashMap<>();
   /** Ticks a block takes one builder at the usual speed; how long it waits for its material before fetching it itself. */
   static final float TICKS = 40.0F;
   static final long PATIENCE = 2400L;
   static final long FETCH = 400L;
   static final int BATCH = 16;

   /** What {@code state} is built of, of what the village is brought: wood, stone, or neither (the builder's own odds and ends). */
   public static com.wildminds.job.Supplies.@Nullable Supply material(BlockState state) {
      if (state.isAir()) {
         return null;
      }

      if (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_SLABS)
         || state.is(BlockTags.WOODEN_FENCES) || state.is(BlockTags.WOODEN_DOORS) || state.is(BlockTags.WOODEN_TRAPDOORS) || state.is(BlockTags.FENCE_GATES)) {
         return com.wildminds.job.Supplies.Supply.WOOD;
      }

      var sound = state.getSoundType();
      return sound == net.minecraft.world.level.block.SoundType.STONE || sound == net.minecraft.world.level.block.SoundType.DEEPSLATE
         || sound == net.minecraft.world.level.block.SoundType.DEEPSLATE_BRICKS || sound == net.minecraft.world.level.block.SoundType.POLISHED_DEEPSLATE
         || sound == net.minecraft.world.level.block.SoundType.MUD_BRICKS ? com.wildminds.job.Supplies.Supply.STONE : null;
   }

   /** How much of {@code s} is still to go into {@code p}'s house. */
   static int left(ServerLevel level, Project p, com.wildminds.job.Supplies.Supply s) {
      List<StructureTemplate.StructureBlockInfo> plan = plan(level, p);
      int n = 0;
      for (int i = p.placed(); i < plan.size(); i++) {
         if (material(plan.get(i).state()) == s) {
            n++;
         }
      }

      return n;
   }

   /** Whether {@code b} is free to build just now: by day, awake, not in danger, at a meal, a wedding, the market or a ceremony. */
   static boolean free(ServerLevel level, Villager b) {
      long t = level.getOverworldClockTime() % 24000L;
      return t >= 1000L && t < 11500L && !b.isSleeping() && !b.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.PANIC)
         && !com.wildminds.villager.Families.wedding(b) && !Crown.busy(b) && !Market.selling(b) && com.wildminds.villager.Meals.doing(b) == null;
   }

   /** The builder places the next block (or, at the start, a run of the air that clears the site), as its materials allow. */
   static Project step(ServerLevel level, Project p, long now) {
      List<StructureTemplate.StructureBlockInfo> plan = plan(level, p);
      if (p.placed() == 0 && Blend.on() && !plan.isEmpty() && CLEARED.add(p.site())) {
         // (the trees where it goes felled first)
         Blend.clear(level, box(plan), p.site().getY());
      }

      if (p.placed() >= plan.size()) {
         if (Blend.on() && !plan.isEmpty()) {
            // (done: settled into the land about it)
            Blend.settle(level, box(plan), p.site().getY(), Blend.Kind.HOUSE, c -> false, level.getRandom());
         }

         Villager b = builder(level, p);
         if (b != null) {
            say(level, b, pick(b, "There! A fine new house.", "Done! Who wants to see inside?", "Finished. Not bad, if I say so myself."), 100);
            done(b);
         }

         finished(p);
         return p.with(p.placed(), PATH, p.builder());
      }

      Villager b = builder(level, p);
      if (b == null || !free(level, b)) {
         return p;
      }

      BUILDERS.put(b, p);
      BlockPos site = p.site();
      // gone to fetch wood or stone: off it goes, and back with it
      Fetch f = FETCHING.get(site);
      if (f != null) {
         if (now < f.until()) {
            if (now % 20L == 0L || !b.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
               b.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(f.to(), 0.6F, 2));
            }

            b.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(f.supply() == com.wildminds.job.Supplies.Supply.WOOD ? Items.IRON_AXE : Items.IRON_PICKAXE));
            ABOUT.put(site, "Fetching " + f.supply().said + " for the new house");
            return p.with(p.placed(), BUILD, Optional.of(b.getUUID()));
         }

         FETCHING.remove(site);
         com.wildminds.job.Supplies.add(b, f.supply(), BATCH);
         Speech.say(b, Net.SPEECH, Component.literal(pick(b, "Back with the " + f.supply().said + ".", "That'll keep us going a while.",
            "Heavy work, fetching " + f.supply().said + ".")), 60);
      }

      helpers(level, p, b, now);
      StructureTemplate.StructureBlockInfo next = plan.get(p.placed());
      // what the next block is built of: had, or brought, or fetched
      com.wildminds.job.Supplies.Supply of = com.wildminds.job.Supplies.on() ? material(next.state()) : null;
      if (of != null && com.wildminds.job.Supplies.have(b, of) < 1) {
         com.wildminds.job.Supplies.forHouse(b, of, Math.min(32, left(level, p, of)));
         long[] w = WAITING.get(site);
         if (w == null || w[1] != of.ordinal()) {
            w = new long[] {now, of.ordinal()};
            WAITING.put(site, w);
         }

         Villager from = com.wildminds.job.Supplies.bringer(level, b, of);
         long patience = (long)(PATIENCE / Math.max(0.05, Config.get.villages.buildSpeed));
         if (from != null && from != b && now - w[0] < patience) {
            // (its supplier will bring it, with the rest of the village's)
            ABOUT.put(site, "Waiting for " + of.said + " from " + Names.of(from) + ", for the new house");
            if (now - w[0] == 20L || b.getRandom().nextInt(900) == 0) {
               Speech.say(b, Net.SPEECH, Component.literal(pick(b, "Can't go on without " + of.said + ". " + Names.of(from) + "?",
                  "We're out of " + of.said + ". Waiting on " + Names.of(from) + ".")), 60);
            }

            return p.with(p.placed(), BUILD, Optional.of(b.getUUID()));
         }

         // nobody brings it (or it has waited long enough): it goes and fetches some itself
         WAITING.remove(site);
         double dx = site.getX() - p.bell().getX();
         double dz = site.getZ() - p.bell().getZ();
         double len = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
         BlockPos to = site.offset((int)Math.round(dx / len * 14.0), 0, (int)Math.round(dz / len * 14.0));
         int g = ground(level, to.getX(), to.getZ(), site.getY());
         to = new BlockPos(to.getX(), g == Integer.MIN_VALUE ? site.getY() : g + 1, to.getZ());
         FETCHING.put(site, new Fetch(of, now + (long)(FETCH / Math.max(0.05, Config.get.villages.buildSpeed)), to));
         Speech.say(b, Net.SPEECH, Component.literal(from != null && from != b ? pick(b, "Can't wait on " + Names.of(from) + " forever. I'll fetch it myself.")
            : pick(b, "Out of " + of.said + ". Back soon!", "I'll go and get some " + of.said + ".")), 60);
         return p.with(p.placed(), BUILD, Optional.of(b.getUUID()));
      }

      WAITING.remove(site);
      // it goes over to the house, and works there from outside it (never stood where a wall goes up)
      if (b.distanceToSqr(next.pos().getX() + 0.5, next.pos().getY(), next.pos().getZ() + 0.5) > 64.0) {
         if (now % 20L == 0L || !b.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            b.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(outside(level, p, 0), 0.6F, 1));
         }

         if (b.distanceToSqr(site.getX(), site.getY(), site.getZ()) > 400.0) {
            ABOUT.put(site, "On the way to build the new house");
            return p.with(p.placed(), BUILD, Optional.of(b.getUUID()));
         }
      }

      // its pace: a block every couple of seconds alone, quicker with hands to help
      int near = 0;
      for (Villager h : HELPERS.getOrDefault(site, Set.of())) {
         if (h.distanceToSqr(site.getX() + 0.5, site.getY(), site.getZ() + 0.5) < 144.0) {
            near++;
         }
      }

      float pace = PACE.getOrDefault(site, 0.0F) + 4.0F / TICKS * (float)Config.get.villages.buildSpeed * (1.0F + 0.5F * near);
      if (pace < 1.0F) {
         PACE.put(site, pace);
         ABOUT.put(site, null);
         return p.with(p.placed(), BUILD, Optional.of(b.getUUID()));
      }

      // (nobody where the next block goes: a villager or an animal is moved out of the way; a player is asked to move)
      if (!next.state().isAir()) {
         for (net.minecraft.world.entity.LivingEntity e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
            new net.minecraft.world.phys.AABB(next.pos()), net.minecraft.world.entity.LivingEntity::isAlive)) {
            if (e instanceof ServerPlayer pl) {
               if (b.getRandom().nextInt(10) == 0 && !Speech.spokeWithin(b, 100)) {
                  Speech.say(b, Net.SPEECH, Component.literal(pick(b, "Mind out, " + pl.getName().getString() + "! You're where the wall goes.",
                     "Step aside, would you? I can't build through you.")), 60);
               }

               PACE.put(site, pace);
               ABOUT.put(site, null);
               return p.with(p.placed(), BUILD, Optional.of(b.getUUID()));
            }

            BlockPos out = outside(level, p, e.getRandom().nextInt(5) - 2);
            e.teleportTo(out.getX() + 0.5, out.getY(), out.getZ() + 0.5);
            if (e instanceof com.wildminds.folk.WildFolk in && !Speech.spokeWithin(in, 100)) {
               Speech.say(in, Net.SPEECH, Component.literal(pick(in, "Whoa! Out of the way, then.", "Oops, wrong side of the wall!")), 50);
            }
         }
      }

      PACE.put(site, pace - 1.0F);
      ABOUT.put(site, null);
      int placed = p.placed();
      int n = next.state().isAir() ? 16 : 1;
      for (int k = 0; k < n && placed < plan.size(); k++) {
         StructureTemplate.StructureBlockInfo info = plan.get(placed++);
         if (!next.state().isAir() && info.state().isAir()) {
            placed--;
            break;
         }

         level.setBlock(info.pos(), info.state(), 2 | 16);
         if (!info.state().isAir()) {
            if (of != null) {
               com.wildminds.job.Supplies.take(b, of, 1);
            }

            b.swing(InteractionHand.MAIN_HAND);
            b.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(info.pos()));
            level.playSound(null, info.pos(), info.state().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.8F, 0.9F);
            // (a carpenter or mason the better at its trade for it)
            String job = b.getVillagerData().profession().unwrapKey().map(key -> key.identifier().getPath()).orElse("");
            if ((job.equals("carpenter") || job.equals("mason")) && placed % 12 == 0) {
               com.wildminds.job.Practice.did(level, b, "house", 1.2F, null);
            }
         }
      }

      hold(level, p);
      ItemStack held = new ItemStack(next.state().getBlock().asItem());
      b.setItemSlot(EquipmentSlot.MAINHAND, held.isEmpty() ? new ItemStack(Items.OAK_PLANKS) : held);
      if (b.getRandom().nextInt(120) == 0) {
         Speech.say(b, Net.SPEECH, Component.literal(near > 0 ? pick(b, "Many hands, light work!", "Hold that steady, would you?", "Nearly there, all!")
            : pick(b, "Measure twice, cut once.", "Up she goes!", "Mind the scaffolding!", "Hand me that plank, would you?")), 60);
      }

      return p.with(placed, BUILD, Optional.of(b.getUUID()));
   }

   /** The heads of the beds in {@code p}'s house (where the village's homes are), in its plan. */
   static List<BlockPos> bedHeads(ServerLevel level, Project p) {
      List<BlockPos> out = new ArrayList<>();
      for (StructureTemplate.StructureBlockInfo b : plan(level, p)) {
         if (b.state().is(BlockTags.BEDS) && b.state().getValue(net.minecraft.world.level.block.BedBlock.PART)
            == net.minecraft.world.level.block.state.properties.BedPart.HEAD) {
            out.add(b.pos());
         }
      }

      return out;
   }

   /** The beds put in so far kept for whom the house is for. */
   static void hold(ServerLevel level, Project p) {
      Set<BlockPos> held = HELD.computeIfAbsent(p.site(), k -> new HashSet<>());
      for (BlockPos bed : bedHeads(level, p)) {
         if (held.contains(bed) || !level.getBlockState(bed).is(BlockTags.BEDS)) {
            continue;
         }

         // (the bed's place in the world's homes comes a moment after it is put in: taken as soon as it is there)
         if (level.getPoiManager().take(h -> h.is(PoiTypes.HOME), (h, at) -> at.equals(bed), bed, 1).isPresent()) {
            held.add(bed);
         }
      }
   }

   /** Whether {@code v} is of the village at {@code p}'s bell (it meets there), or is to live in the house. */
   static boolean ours(ServerLevel level, Project p, Villager v) {
      return p.movers().contains(v.getUUID()) || v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension())
         .map(g -> g.pos().equals(p.bell())).orElse(false);
   }

   /** A spot just outside {@code p}'s house, on the bell's side: where those building it stand (never inside its walls). */
   static BlockPos outside(ServerLevel level, Project p, int lean) {
      BlockPos site = p.site();
      double dx = p.bell().getX() - site.getX();
      double dz = p.bell().getZ() - site.getZ();
      double len = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
      // (along the front, a little to one side or the other for each of them)
      double out = half(piece(level, p)) + 2.5;
      int x = site.getX() + (int)Math.round(dx / len * out - dz / len * lean);
      int z = site.getZ() + (int)Math.round(dz / len * out + dx / len * lean);
      int g = ground(level, x, z, site.getY());
      return new BlockPos(x, g == Integer.MIN_VALUE ? site.getY() + 1 : g + 1, z);
   }

   /** Whether {@code v} has the time to lend a hand: at its leisure (not at work, asleep, or busy with something). */
   static boolean leisure(Villager v) {
      var act = v.getBrain().getActiveNonCoreActivity().orElse(null);
      return (act == net.minecraft.world.entity.schedule.Activity.IDLE || act == net.minecraft.world.entity.schedule.Activity.MEET
         || act == net.minecraft.world.entity.schedule.Activity.PLAY) && !v.isSleeping() && com.wildminds.job.Workshop.doing(v) == null
         && !com.wildminds.job.Workshop.atBench(v);
   }

   /** Neighbours at their leisure (and those who will live there) come and lend {@code b} a hand: three at most. */
   static void helpers(ServerLevel level, Project p, Villager b, long now) {
      BlockPos site = p.site();
      Set<Villager> hands = HELPERS.computeIfAbsent(site, k -> new HashSet<>());
      hands.removeIf(h -> {
         boolean gone = !h.isAlive() || h.level() != level || h.isSleeping() || h == b || !ours(level, p, h)
            || !(leisure(h) || p.movers().contains(h.getUUID()) && free(level, h)) || h.distanceToSqr(site.getX(), site.getY(), site.getZ()) > 48.0 * 48.0;
         if (gone) {
            letGo(h);
         }

         return gone;
      });
      if (now % 100L == 0L && hands.size() < 3) {
         for (Villager o : com.wildminds.folk.Folk.near(level, new net.minecraft.world.phys.AABB(site).inflate(32.0, 6.0, 32.0), o -> o != b
            && o.isAlive() && !o.isBaby() && !hands.contains(o) && !HELPING.containsKey(o) && !BUILDERS.containsKey(o) && ours(level, p, o)
            && (leisure(o) || p.movers().contains(o.getUUID()) && free(level, o)))) {
            hands.add(o);
            HELPING.put(o, site);
            Speech.say(o, Net.SPEECH, Component.literal(p.movers().contains(o.getUUID()) ? pick(o, "My own house! I'll help!", "Let me help, it's ours!")
               : pick(o, "I'll lend a hand!", "Need another pair of hands?", "Here, let me help.")), 60);
            if (hands.size() >= 3) {
               break;
            }
         }
      }

      int lean = 0;
      for (Villager h : hands) {
         // (each at its own place along the front of the house, outside it)
         BlockPos spot = outside(level, p, (lean++ % 2 == 0 ? 3 : -3) * (1 + lean / 2));
         if (h.distanceToSqr(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5) > 4.0) {
            if (now % 20L == 0L || !h.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
               h.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(spot, 0.6F, 0));
            }

            continue;
         }

         if (now % 12L == 0L) {
            h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(h.getRandom().nextBoolean() ? Items.OAK_PLANKS : Items.COBBLESTONE));
            h.swing(InteractionHand.MAIN_HAND);
            h.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(site.above(1 + h.getRandom().nextInt(3))));
         }
      }
   }

   /** {@code h} stops helping (what it held for the work put down). */
   static void letGo(Villager h) {
      HELPING.remove(h);
      if (h.getMainHandItem().is(Items.OAK_PLANKS) || h.getMainHandItem().is(Items.COBBLESTONE)) {
         h.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
      }
   }

   /** {@code p}'s house is built: its helpers go back to what they were about, and its builder stops asking for materials. */
   static void finished(Project p) {
      for (Villager h : HELPERS.getOrDefault(p.site(), Set.of())) {
         letGo(h);
      }

      HELPERS.remove(p.site());
      PACE.remove(p.site());
      ABOUT.remove(p.site());
      FETCHING.remove(p.site());
      WAITING.remove(p.site());
      for (Map.Entry<Villager, Project> e : BUILDERS.entrySet()) {
         if (e.getValue().site().equals(p.site())) {
            com.wildminds.job.Supplies.forHouse(e.getKey(), com.wildminds.job.Supplies.Supply.WOOD, 0);
            com.wildminds.job.Supplies.forHouse(e.getKey(), com.wildminds.job.Supplies.Supply.STONE, 0);
         }
      }
   }

   /**
    * Its builder: the one chosen, if alive and near; else, of the village (those who meet at its bell, and those who will
    * live there), the carpenter, the mason, one who will live there, or whoever is nearest.
    */
   static @Nullable Villager builder(ServerLevel level, Project p) {
      if (p.builder().isPresent() && level.getEntity(p.builder().get()) instanceof com.wildminds.folk.WildFolk v && v.isAlive()) {
         return v;
      }

      List<Villager> near = com.wildminds.folk.Folk.near(level, new net.minecraft.world.phys.AABB(p.bell()).inflate(VILLAGE),
         v -> v.isAlive() && !v.isBaby() && ours(level, p, v));
      return near.stream().min(Comparator.<Villager>comparingInt(v -> v.getVillagerData().profession().unwrapKey()
            .map(k -> k.identifier().getPath().equals("carpenter") ? 0 : k.identifier().getPath().equals("mason") ? 1 : p.movers().contains(v.getUUID()) ? 2 : 3)
            .orElse(p.movers().contains(v.getUUID()) ? 2 : 3))
         .thenComparingDouble(v -> v.distanceToSqr(p.site().getX(), p.site().getY(), p.site().getZ()))).orElse(null);
   }

   static void done(Villager b) {
      BUILDERS.remove(b);
      com.wildminds.job.Supplies.forHouse(b, com.wildminds.job.Supplies.Supply.WOOD, 0);
      com.wildminds.job.Supplies.forHouse(b, com.wildminds.job.Supplies.Supply.STONE, 0);
      ItemStack held = b.getMainHandItem();
      if (held.is(Items.OAK_PLANKS) || held.is(Items.IRON_AXE) || held.is(Items.IRON_PICKAXE) || held.getItem() instanceof net.minecraft.world.item.BlockItem) {
         b.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
      }
   }

   /**
    * Whether {@code v} is building a house just now, or helping, and how it goes ("Building a new house (40%), 2 helping",
    * "Waiting for wood from Saskia, for the new house", "Helping build the new house"); null if neither.
    */
   public static @Nullable String building(Villager v) {
      if (!(v.level() instanceof ServerLevel level)) {
         return null;
      }

      BlockPos helps = HELPING.get(v);
      if (helps != null) {
         return saved(level).projects().stream().anyMatch(q -> q.site().equals(helps) && BUILD.equals(q.stage())) ? "Helping build the new house" : null;
      }

      Project p = BUILDERS.get(v);
      if (p == null) {
         return null;
      }

      Project now = saved(level).projects().stream().filter(q -> q.site().equals(p.site())).findFirst().orElse(null);
      if (now == null || !BUILD.equals(now.stage())) {
         BUILDERS.remove(v);
         return null;
      }

      String about = ABOUT.get(now.site());
      if (about != null) {
         return about;
      }

      int of = Math.max(1, plan(level, now).size());
      int hands = HELPERS.getOrDefault(now.site(), Set.of()).size();
      String what = now.piece().isEmpty() ? "new house" : piece(level, now).title();
      return "Building " + (now.piece().isEmpty() ? "a " : com.wildminds.job.Products.article(what) + " ") + what + " (" + Math.min(99, now.placed() * 100 / of)
         + "%)" + (hands > 0 ? ", " + hands + " helping" : "");
   }

   /**
    * {@code pl} hands {@code v} what it holds ({@code held}): if {@code v} is building a house that still wants that (logs
    * or planks, cobblestone or stone), it takes what the house needs of it, with thanks. True if it did.
    */
   public static boolean handed(Villager v, ServerPlayer pl, ItemStack held) {
      Project p = BUILDERS.get(v);
      if (p == null || !(v.level() instanceof ServerLevel level) || held.isEmpty()) {
         return false;
      }

      for (com.wildminds.job.Supplies.Supply s : List.of(com.wildminds.job.Supplies.Supply.WOOD, com.wildminds.job.Supplies.Supply.STONE)) {
         int each = com.wildminds.job.Requests.units(s, held);
         if (each == 0) {
            continue;
         }

         int wanted = left(level, p, s) - com.wildminds.job.Supplies.have(v, s);
         if (wanted <= 0) {
            Speech.force(v, Net.SPEECH, Component.literal("Kind of you, but we've " + s.said + " enough for it now."), 60, 0);
            return true;
         }

         int n = Math.min(held.getCount(), (wanted + each - 1) / each);
         if (!pl.getAbilities().instabuild) {
            held.shrink(n);
         }

         com.wildminds.job.Supplies.add(v, s, n * each);
         WAITING.remove(p.site());
         v.getGossips().add(pl.getUUID(), net.minecraft.world.entity.ai.gossip.GossipType.MINOR_POSITIVE, 6);
         v.swing(InteractionHand.MAIN_HAND);
         Speech.force(v, Net.SPEECH, Component.literal(pick(v, "Just what the house needed! Thank you, " + pl.getName().getString() + ".",
            "Oh, " + s.said + "! That'll save me a trip. Thank you!")), 70, 0);
         return true;
      }

      return false;
   }

   // ---- the path

   /** Where the new house's door is (just outside it). */
   static BlockPos door(ServerLevel level, Project p) {
      Piece pc = piece(level, p);
      return origin(pc, p.site()).offset(StructureTemplate.calculateRelativePosition(placing(pc, p.turns()), pc.door()));
   }

   /** Tests: where the door of the house last built for {@code bell} is (the block of its lower half: in from the doorstep, and up one). */
   public static BlockPos doorOf(ServerLevel level, BlockPos bell) {
      Project p = LAST.get(bell);
      if (p == null) {
         return BlockPos.ZERO;
      }

      Piece pc = piece(level, p);
      BlockPos in = pc.door().relative(pc.front().getOpposite()).above();
      return origin(pc, p.site()).offset(StructureTemplate.calculateRelativePosition(placing(pc, p.turns()), in));
   }

   /** The last house built for each bell (tests). */
   static final Map<BlockPos, Project> LAST = new HashMap<>();

   /**
    * A road from its door to the bell (Roads: a way found round the village's buildings), laid in the village's style,
    * and only on the village's own ground: within its land (territories) and not far from its bell, so no road is ever
    * laid out in the wild.
    */
   static Project path(ServerLevel level, Project p) {
      BlockPos from = door(level, p);
      int laid = 0;
      try {
         java.util.function.Predicate<BlockPos> inside = villageGround(level, p.bell(), from);
         // (the new house itself read as level ground: its roof is no cliff to go round)
         List<BlockPos> way = Roads.find(level, from, p.bell(), p.site(), 4, inside);
         if (way.size() >= 2) {
            laid = Roads.lay(level, way, p.style(), inside);
         }

         if (laid == 0) {
            // (no way found, or one along streets already there: a plain path straight from the door to the bell, then)
            laid = trodden(level, List.of(from, p.bell()));
         }
      } catch (RuntimeException e) {
         WildMinds.LOGGER.warn("Wild Minds: no path laid to the new house at {}: {}", p.site(), e.toString());
      }

      LAID.put(p.site(), laid);
      LAST.put(p.bell(), p);
      return p.with(p.placed(), ARRIVE, p.builder());
   }

   /**
    * The ground a road to {@code door} may be laid on: not much further from the bell than the door is (a little room to
    * go round a house), and, where villages have land, the land of the village the bell rings for. Never the wild.
    */
   static java.util.function.Predicate<BlockPos> villageGround(ServerLevel level, BlockPos bell, BlockPos door) {
      double reach = Math.max(16.0, Math.sqrt(door.distSqr(bell)) * 1.5 + 8.0);
      Realm.Settlement town = Land.on() ? Land.at(level, bell) : null;
      return pos -> {
         double dx = pos.getX() - bell.getX();
         double dz = pos.getZ() - bell.getZ();
         if (dx * dx + dz * dz > reach * reach) {
            return false;
         }

         if (town == null) {
            return true;
         }

         Realm.Settlement here = Land.at(level, pos);
         return here != null && here.id().equals(town.id());
      };
   }

   /** A trodden path (one wide) along {@code waypoints}, on the grass or dirt there; how many blocks it took. */
   static int trodden(ServerLevel level, List<BlockPos> waypoints) {
      int n = 0;
      for (int i = 0; i + 1 < waypoints.size(); i++) {
         BlockPos a = waypoints.get(i);
         BlockPos b = waypoints.get(i + 1);
         int steps = Math.max(1, (int)Math.ceil(Math.sqrt(a.distSqr(b))));
         for (int k = 0; k <= steps; k++) {
            int x = a.getX() + Math.round((b.getX() - a.getX()) * (float)k / steps);
            int z = a.getZ() + Math.round((b.getZ() - a.getZ()) * (float)k / steps);
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            BlockState st = level.getBlockState(top);
            if ((st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT)) && level.getBlockState(top.above()).isAir()) {
               level.setBlock(top, Blocks.DIRT_PATH.defaultBlockState(), 3);
               n++;
            }
         }
      }

      return n;
   }

   /** How many path blocks were laid to each new house (tests). */
   public static final Map<BlockPos, Integer> LAID = new HashMap<>();

   // ---- the newcomer

   /**
    * The house is lived in: the newlyweds it was built for, or whoever had no bed, move in (each to a bed of it); for work
    * going begging, a traveller comes from another settlement of the kingdom to take it up, and moves in. A house built
    * for the village's children to grow into keeps its beds for them.
    */
   static @Nullable Project arrive(ServerLevel level, Project p) {
      // (the beds kept for them, given up to them)
      hold(level, p);
      for (BlockPos bed : HELD.getOrDefault(p.site(), Set.of())) {
         level.getPoiManager().release(bed);
      }

      HELD.remove(p.site());
      if (!p.piece().isEmpty()) {
         built(level, p.bell(), p.piece());
      }

      if (CIVIC.equals(p.why()) || HALL.equals(p.why())) {
         // a town's building, or the Sovereign's hall: there it stands
         SETTLED.put(p.site(), "built");
         String what = piece(level, p).title();
         Villager b = builder(level, p);
         Realm.Settlement town = Realm.on() ? Realm.at(level, p.bell()) : null;
         Villager sovereign = HALL.equals(p.why()) && town != null ? Crown.courtOf(level, town.realm()).sovereign()
            .map(id -> level.getEntity(id) instanceof com.wildminds.folk.WildFolk sv && sv.isAlive() ? sv : null).orElse(null) : null;
         if (sovereign != null) {
            say(level, sovereign, pick(sovereign, "A " + what + " worthy of " + town.realm().said + "! I thank you all.",
               "From this " + what + " I shall hold court. Well built, my people!"), 120);
         } else if (b != null) {
            say(level, b, pick(b, "There stands our new " + what + "!", "Done! The finest " + what + " for miles."), 120);
         }

         return null;
      }

      List<BlockPos> beds = beds(level, p);
      List<Villager> movers = new ArrayList<>();
      for (UUID id : p.movers()) {
         if (level.getEntity(id) instanceof com.wildminds.folk.WildFolk v && v.isAlive()) {
            movers.add(v);
         }
      }

      if (!movers.isEmpty()) {
         List<UUID> moved = new ArrayList<>();
         for (int i = 0; i < movers.size(); i++) {
            Villager v = movers.get(i);
            move(level, v, i < beds.size() ? beds.get(i) : null, door(level, p));
            moved.add(v.getUUID());
         }

         MOVED.put(p.site(), moved);
         SETTLED.put(p.site(), "moved in");
         Villager first = movers.getFirst();
         say(level, first, WED.equals(p.why()) ? pick(first, "Our own home at last!", "A home of our own! Thank you, everyone!")
            : FARM.equals(p.why()) ? pick(first, "Our own land to work! The village won't go hungry.", "A homestead of our own! We'll bring the harvest in.")
            : pick(first, "A bed of my own at last!", "My own place! Thank you, all."), 120);
         return null;
      }

      if (CROWDED.equals(p.why())) {
         SETTLED.put(p.site(), "room to grow");
         Villager b = builder(level, p);
         if (b != null) {
            say(level, b, pick(b, "There! Room now for the little ones to grow.", "That's room for the village to grow into."), 100);
         }

         return null;
      }

      // a traveller, from another settlement of the kingdom (or from beyond it), come for the work
      BlockPos away = arrival(level, p);
      Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.EVENT);
      if (v == null) {
         return null;
      }

      v.snapTo(away.getX() + 0.5, away.getY(), away.getZ() + 0.5, 0.0F, 0.0F);
      v.setVillagerData(v.getVillagerData().withType(level.registryAccess(), switch (p.style()) {
         case "desert" -> VillagerType.DESERT;
         case "savanna" -> VillagerType.SAVANNA;
         case "snowy" -> VillagerType.SNOW;
         case "taiga" -> VillagerType.TAIGA;
         default -> VillagerType.PLAINS;
      }));
      level.addFreshEntity(v);
      move(level, v, beds.isEmpty() ? null : beds.getFirst(), door(level, p));
      ARRIVED.put(p.site(), v.getUUID());
      SETTLED.put(p.site(), "traveller");
      Realm.Settlement here = Realm.on() ? Realm.at(level, p.bell()) : null;
      String from = null;
      if (here != null) {
         List<Realm.Settlement> others = Realm.saved(level).settlements().stream().filter(o -> o.kingdom().equals(here.kingdom())
            && !o.id().equals(here.id())).toList();
         if (!others.isEmpty()) {
            from = others.get(v.getRandom().nextInt(others.size())).name();
         }
      }

      if (from == null) {
         from = pick(v, "over the hills", "down the river", "the next valley over", "a long way off");
      }

      String place = here == null ? "this village" : here.name();
      say(level, v, p.trade().isEmpty() ? pick(v, "Good day! I'm " + Names.of(v) + ", from " + from + ". I heard there's a house going here?")
         : pick(v, "Good day! I'm " + Names.of(v) + ", from " + from + ". Word reached us " + place + " needs " + com.wildminds.job.Products.article(p.trade()) + " "
            + p.trade() + ".", "Hello! " + Names.of(v) + ", from " + from + ". Is this where they want " + com.wildminds.job.Products.article(p.trade()) + " "
            + p.trade() + "?"), 120);
      return null;
   }

   /** The free beds in {@code p}'s house. */
   static List<BlockPos> beds(ServerLevel level, Project p) {
      BlockPos c = p.site();
      Piece pc = piece(level, p);
      int h = half(pc) + 1;
      return level.getPoiManager().findAll(t -> t.is(PoiTypes.HOME), b -> Math.abs(b.getX() - c.getX()) <= h && Math.abs(b.getZ() - c.getZ()) <= h
         && b.getY() >= c.getY() - 1 && b.getY() <= c.getY() + pc.size().getY(), c, h + 3, PoiManager.Occupancy.HAS_SPACE)
         .sorted(Comparator.comparingLong(BlockPos::asLong)).toList();
   }

   /** {@code v} moves into the new house: its bed there (its old one given up), and it walks to its door. */
   static void move(ServerLevel level, Villager v, @Nullable BlockPos bed, BlockPos door) {
      PoiManager pois = level.getPoiManager();
      if (bed != null) {
         BlockPos old = home(level, v);
         if (old != null && !old.equals(bed)) {
            pois.release(old);
         }

         pois.take(h -> h.is(PoiTypes.HOME), (h, at) -> at.equals(bed), bed, 1);
         v.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bed));
      }

      v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(door, 0.6F, 1));
   }

   /** Where a traveller comes into sight: out beyond the new house, away from the bell, on firm, dry, loaded ground. */
   static BlockPos arrival(ServerLevel level, Project p) {
      BlockPos site = p.site();
      double dx = site.getX() - p.bell().getX();
      double dz = site.getZ() - p.bell().getZ();
      double len = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
      for (int d = 32; d >= 12; d -= 4) {
         int x = site.getX() + (int)Math.round(dx / len * d);
         int z = site.getZ() + (int)Math.round(dz / len * d);
         BlockPos c = new BlockPos(x, site.getY(), z);
         if (!level.isLoaded(c)) {
            continue;
         }

         int g = ground(level, x, z, site.getY());
         BlockPos at = new BlockPos(x, g + 1, z);
         if (g != Integer.MIN_VALUE && level.getBlockState(at.below()).getFluidState().isEmpty()) {
            return at;
         }
      }

      return site.offset(0, 1, 0);
   }

   /** How each new house was settled (tests): "traveller", "moved in", or "room to grow". */
   public static final Map<BlockPos, String> SETTLED = new HashMap<>();

   /** Who moved into each new house built for them (tests). */
   public static final Map<BlockPos, List<UUID>> MOVED = new HashMap<>();

   /**
    * Tests only: when set, only these bells hold votes of their own accord (tests call them themselves). The test world's
    * arenas stand close together, bedless: every bell in it would vote for a house for its homeless, and build it in
    * another test's way.
    */
   public static @Nullable Set<BlockPos> ONLY = null;

   /** Tests: the world's projects and votes forgotten (the test world is kept from one run to the next). */
   public static void forgetAll(ServerLevel level) {
      level.setAttached(GROWTH, new Saved(List.of(), Map.of(), Map.of()));
      VOTES.clear();
      PLANS.clear();
   }

   /** How each bell's last vote went (tests). */
   public static final Map<BlockPos, String> RESULTS = new HashMap<>();

   /** Tests: every vote goes this way (null: as the voters' moods take them). */
   public static @Nullable Boolean RIGGED;

   /** Who arrived at each new house (tests). */
   public static final Map<BlockPos, UUID> ARRIVED = new HashMap<>();

   // ---- saying it

   static void say(ServerLevel level, Villager v, String text, int ticks) {
      Speech.force(v, Net.SPEECH, Component.literal(text), ticks, 0);
      Component line = Component.literal(Names.of(v)).withStyle(ChatFormatting.GOLD).append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(text).withStyle(ChatFormatting.WHITE));
      for (ServerPlayer pl : level.players()) {
         if (pl.distanceTo(v) < 48.0 && Config.get.villagers.chatLines) {
            pl.sendSystemMessage(line);
         }
      }
   }

   static String pick(Villager v, String... lines) {
      return lines[v.getRandom().nextInt(lines.length)];
   }

   /** For whom {@code p}'s house is ("for Fenna and Ada, newlyweds", "for a new librarian", "for the children to grow into"). */
   public static String forWhom(ServerLevel level, Project p) {
      List<String> names = new ArrayList<>();
      for (UUID id : p.movers()) {
         if (level.getEntity(id) instanceof com.wildminds.folk.WildFolk v) {
            names.add(Names.of(v));
         }
      }

      if (WED.equals(p.why())) {
         return names.size() == 2 ? "for " + names.get(0) + " and " + names.get(1) + ", newlyweds" : "for newlyweds";
      }

      if (CROWDED.equals(p.why())) {
         return names.isEmpty() ? "for the children to grow into" : "for " + names.getFirst() + ", who had no bed";
      }

      String what = piece(level, p).title();
      if (CIVIC.equals(p.why())) {
         return "the town's new " + what;
      }

      if (FARM.equals(p.why())) {
         return names.isEmpty() ? "a homestead, for a farming family" : "a homestead, for " + String.join(" and ", names);
      }

      if (HALL.equals(p.why())) {
         return "a " + what + " for the Sovereign";
      }

      if (TRADE.equals(p.why())) {
         return com.wildminds.job.Products.article(what) + " " + what + ", for a new " + p.trade();
      }

      return p.trade().isEmpty() ? "for a newcomer" : "for a new " + p.trade();
   }

   /** How far along {@code p}'s house is (0 to 1). */
   public static float progress(ServerLevel level, Project p) {
      return p.placed() / (float)Math.max(1, plan(level, p).size());
   }

   /** All projects of a world (tests, the village ledger). */
   public static List<Project> projects(ServerLevel level) {
      return saved(level).projects();
   }
}

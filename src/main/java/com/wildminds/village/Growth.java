package com.wildminds.village;

import com.finndog.moogs_paths.data.MoogsPathsDatapackRegistries;
import com.finndog.moogs_paths.data.PathType;
import com.finndog.moogs_paths.world.PathFinder;
import com.finndog.moogs_paths.world.PathRasteriser;
import com.finndog.moogs_paths.world.PlacementGuard;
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
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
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
 * Villages that grow. When a village has a workstation no one works at, no one free to take it up, and no bed to
 * spare, the villagers gathered at its bell put it to a vote: each says aye or nay (as their mood takes them), and the
 * first of them gives the result. If it carries, a builder (the carpenter if there is one, else the mason, else whoever
 * is handiest) goes to a clear, level spot near the bell and builds a cottage there, a block at a time (its footing
 * carried down to the ground by Moog's Structure Lib's pillar processor; its blocks read through the library's template
 * accessor), facing the bell. When it is done, a path is laid from its door to the bell (Moog's Paths' path finder and
 * path types), and a newcomer walks in from beyond it, to take up the work. A village that votes no asks again the next
 * day. What is being built, and how far along, is saved with the world.
 */
public final class Growth {
   /** One village's house: where its bell and the house are, its style and turn, how far along, what stage, who builds. */
   public record Project(BlockPos bell, BlockPos site, String style, int turns, int placed, String stage, Optional<UUID> builder) {
      static final Codec<Project> CODEC = RecordCodecBuilder.create(i -> i.group(
         BlockPos.CODEC.fieldOf("bell").forGetter(Project::bell),
         BlockPos.CODEC.fieldOf("site").forGetter(Project::site),
         Codec.STRING.fieldOf("style").forGetter(Project::style),
         Codec.INT.fieldOf("turns").forGetter(Project::turns),
         Codec.INT.fieldOf("placed").forGetter(Project::placed),
         Codec.STRING.fieldOf("stage").forGetter(Project::stage),
         UUIDUtil.CODEC.optionalFieldOf("builder").forGetter(Project::builder)
      ).apply(i, Project::new));

      Project with(int placed, String stage, Optional<UUID> builder) {
         return new Project(this.bell, this.site, this.style, this.turns, placed, stage, builder);
      }
   }

   /** What a world's villages are building, and when each last voted (game day). */
   public record Saved(List<Project> projects, Map<String, Long> voted) {
      static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Project.CODEC.listOf().optionalFieldOf("projects", List.of()).forGetter(Saved::projects),
         Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("voted", Map.of()).forGetter(Saved::voted)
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
      final Holder<PoiType> need;
      int next;
      int aye;
      long at;

      Vote(List<Villager> voters, Holder<PoiType> need, long at) {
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
      return s == null ? new Saved(List.of(), Map.of()) : s;
   }

   static void save(ServerLevel level, List<Project> projects, Map<String, Long> voted) {
      level.setAttached(GROWTH, new Saved(List.copyOf(projects), Map.copyOf(voted)));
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
      for (Villager v : level.getEntities(EntityTypes.VILLAGER, Villager::isAlive)) {
         v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos).ifPresent(bells::add);
      }

      Saved saved = saved(level);
      long day = level.getOverworldClockTime() / 24000L;
      for (BlockPos bell : bells) {
         if (VOTES.containsKey(bell) || saved.projects().stream().anyMatch(p -> p.bell().equals(bell))
            || saved.voted().getOrDefault(bell.toShortString(), Long.MIN_VALUE) >= day) {
            continue;
         }

         Holder<PoiType> need = need(level, bell);
         if (need == null) {
            continue;
         }

         // those gathered at the bell (three at least) vote
         List<Villager> voters = level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(bell).inflate(16.0),
            v -> v.isAlive() && !v.isBaby() && !v.isSleeping());
         if (voters.size() < 3) {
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
    * Whether the village at {@code bell} needs a house: the kind of a workstation no one works at (whose trade is not full)
    * when no one is free to take it up and no bed is spare; else null.
    */
   public static @Nullable Holder<PoiType> need(ServerLevel level, BlockPos bell) {
      PoiManager pois = level.getPoiManager();
      int r = (int)VILLAGE;
      List<Villager> people = level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(bell).inflate(VILLAGE), Villager::isAlive);
      for (Villager v : people) {
         if (!v.isBaby() && v.getVillagerData().profession().is(VillagerProfession.NONE)) {
            // someone free to take it up
            return null;
         }
      }

      if (pois.getCountInRange(h -> h.is(PoiTypes.HOME), bell, r, PoiManager.Occupancy.HAS_SPACE) > 0) {
         // a bed to spare: a newcomer may come by the game's own ways
         return null;
      }

      return pois.findAll(h -> h.is(net.minecraft.tags.PoiTypeTags.ACQUIRABLE_JOB_SITE), p -> true, bell, r, PoiManager.Occupancy.HAS_SPACE)
         .map(pos -> pois.getType(pos).orElse(null))
         .filter(h -> h != null && room(level, bell, h))
         .findFirst().orElse(null);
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

      long n = level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(bell).inflate(VILLAGE),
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
            say(level, vote.voters.getFirst(), "Everyone! We've work here and no one to do it, and no bed for a newcomer. Shall we build a house?", 120);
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

            Mood mood = Voice.mood(v);
            float aye = mood == Mood.CHEERFUL ? 0.9F : mood == Mood.CONTENT ? 0.75F : mood == Mood.CROSS || mood == Mood.GLUM ? 0.35F : 0.55F;
            boolean yes = RIGGED != null ? RIGGED : v.getRandom().nextFloat() < aye;
            if (yes) {
               vote.aye++;
            }

            Speech.force(v, Net.SPEECH, Component.literal(yes ? pick(v, "Aye!", "Aye, let's build it.", "Yes! More neighbours!")
               : pick(v, "Nay.", "Not this time.", "We've enough to do already.")), 60, 0);
            continue;
         }

         it.remove();
         Villager speaker = vote.voters.getFirst();
         boolean carried = vote.aye * 2 > vote.voters.size();
         if (!carried) {
            say(level, speaker, vote.aye + " to " + (vote.voters.size() - vote.aye) + ". No house this time, then. We'll talk again tomorrow.", 120);
            continue;
         }

         String style = style(speaker);
         Project p = site(level, bell, style);
         if (p == null) {
            say(level, speaker, vote.aye + " to " + (vote.voters.size() - vote.aye) + ": we build! ...though where, I can't think. There's no room.", 120);
            continue;
         }

         say(level, speaker, vote.aye + " to " + (vote.voters.size() - vote.aye) + ": it's decided. We build a new house!", 120);
         List<Project> projects = new ArrayList<>(saved(level).projects());
         projects.add(p);
         save(level, projects, saved(level).voted());
      }
   }

   /** Starts a vote at {@code bell} now (tests, and /wildminds village vote). */
   public static boolean callVote(ServerLevel level, BlockPos bell) {
      Holder<PoiType> need = need(level, bell);
      List<Villager> voters = level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(bell).inflate(16.0), v -> v.isAlive() && !v.isBaby());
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

   /** A clear, level spot near {@code bell} for a cottage (its door toward the bell), away from other buildings; null if none. */
   static @Nullable Project site(ServerLevel level, BlockPos bell, String style) {
      List<BlockPos> tried = new ArrayList<>();
      for (int r = 10; r <= 28; r += 3) {
         for (int a = 0; a < 16; a++) {
            double t = Math.PI * 2.0 * a / 16.0 + r;
            tried.add(new BlockPos(bell.getX() + (int)Math.round(Math.cos(t) * r), 0, bell.getZ() + (int)Math.round(Math.sin(t) * r)));
         }
      }

      for (BlockPos c : tried) {
         if (!level.isLoaded(c)) {
            continue;
         }

         int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ()) - 1;
         if (Math.abs(ground - bell.getY()) > 6 || !clear(level, c.getX(), ground, c.getZ())) {
            continue;
         }

         // turned so its door (the template's west side) faces the bell
         double dx = bell.getX() - c.getX();
         double dz = bell.getZ() - c.getZ();
         int turns = Math.abs(dx) >= Math.abs(dz) ? (dx < 0 ? 0 : 2) : (dz < 0 ? 1 : 3);
         return new Project(bell, new BlockPos(c.getX(), ground, c.getZ()), style, turns, 0, BUILD, Optional.empty());
      }

      return null;
   }

   /** Whether the nine by nine about {@code x}, {@code z} is level enough, dry, empty above, and clear of other buildings. */
   static boolean clear(ServerLevel level, int x, int ground, int z) {
      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      for (int dx = -4; dx <= 4; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz) - 1;
            if (h < ground - 2 || h > ground + 1) {
               return false;
            }

            BlockState top = level.getBlockState(m.set(x + dx, h, z + dz));
            if (!top.getFluidState().isEmpty() || top.is(BlockTags.LOGS) || top.is(BlockTags.PLANKS)) {
               return false;
            }

            for (int y = ground + 1; y <= ground + 8; y++) {
               BlockState s = level.getBlockState(m.set(x + dx, y, z + dz));
               if (!s.isAir() && !s.canBeReplaced() && !s.is(BlockTags.LEAVES)) {
                  return false;
               }
            }
         }
      }

      return level.getPoiManager().getCountInRange(h -> true, new BlockPos(x, ground, z), 8, PoiManager.Occupancy.ANY) == 0;
   }

   // ---- building

   /** The blocks of {@code p}'s house, where they go and in the order they are placed (its footing laid first). */
   static List<StructureTemplate.StructureBlockInfo> plan(ServerLevel level, Project p) {
      return PLANS.computeIfAbsent(p.site(), k -> {
         StructureTemplate t = level.getStructureManager().get(Identifier.fromNamespaceAndPath("wildminds", "village/" + p.style() + "/settler")).orElse(null);
         if (t == null) {
            return List.of();
         }

         StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(Rotation.values()[p.turns() & 3]).setRotationPivot(new BlockPos(4, 0, 4));
         StructureProcessorList footing = level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST)
            .getValue(Identifier.fromNamespaceAndPath("wildminds", "footing"));
         if (footing != null) {
            footing.list().forEach(settings::addProcessor);
         }

         BlockPos origin = p.site().offset(-4, 0, -4);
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
               boolean inside = dy >= 1 && dy <= 3 && Math.abs(b.pos().getX() - c.getX()) <= 2 && Math.abs(b.pos().getZ() - c.getZ()) <= 2;
               return inside ? 2 : 1;
            })
            .thenComparingInt(b -> b.pos().getY()).thenComparingDouble(b -> -b.pos().distSqr(c)));
         // (turned as the house is: stairs, doors and beds face as they should)
         List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>();
         for (StructureTemplate.StructureBlockInfo b : placed) {
            out.add(new StructureTemplate.StructureBlockInfo(b.pos(), b.state().rotate(Rotation.values()[p.turns() & 3]), b.nbt()));
         }

         return out;
      });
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

         Project q = switch (p.stage()) {
            case BUILD -> step(level, p, now);
            case PATH -> path(level, p);
            case ARRIVE -> arrive(level, p);
            default -> null;
         };
         if (q != p) {
            changed = true;
            if (q == null) {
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

   /** The builder places the next block (or, at the start, a run of the air that clears the site). */
   static Project step(ServerLevel level, Project p, long now) {
      List<StructureTemplate.StructureBlockInfo> plan = plan(level, p);
      if (p.placed() >= plan.size()) {
         Villager b = builder(level, p);
         if (b != null) {
            say(level, b, pick(b, "There! A fine new house.", "Done! Who wants to see inside?", "Finished. Not bad, if I say so myself."), 100);
            done(b);
         }

         return p.with(p.placed(), PATH, p.builder());
      }

      Villager b = builder(level, p);
      if (b == null) {
         return p;
      }

      if (b.isSleeping()) {
         return p;
      }

      int every = Math.max(1, (int)Math.round(4.0 / Math.max(0.05, Config.get.villages.buildSpeed)));
      if ((now / 4L) % every != 0L) {
         return p;
      }

      StructureTemplate.StructureBlockInfo next = plan.get(p.placed());
      // it goes over to where it is working, and works there
      if (b.distanceToSqr(next.pos().getX() + 0.5, next.pos().getY(), next.pos().getZ() + 0.5) > 36.0) {
         if (now % 20L == 0L || !b.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            b.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(p.site(), 0.6F, 3));
         }

         if (b.distanceToSqr(p.site().getX(), p.site().getY(), p.site().getZ()) > 400.0) {
            return p.with(p.placed(), BUILD, Optional.of(b.getUUID()));
         }
      }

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
            b.swing(InteractionHand.MAIN_HAND);
            b.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(info.pos()));
            level.playSound(null, info.pos(), info.state().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.8F, 0.9F);
         }
      }

      BUILDERS.put(b, p);
      b.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.OAK_PLANKS));
      if (b.getRandom().nextInt(120) == 0) {
         Speech.say(b, Net.SPEECH, Component.literal(pick(b, "Measure twice, cut once.", "Up she goes!", "Mind the scaffolding!",
            "Hand me that plank, would you?")), 60);
      }

      return p.with(placed, BUILD, Optional.of(b.getUUID()));
   }

   /** Its builder: the one chosen, if alive and near; else the carpenter, the mason, or whoever is nearest. */
   static @Nullable Villager builder(ServerLevel level, Project p) {
      if (p.builder().isPresent() && level.getEntity(p.builder().get()) instanceof Villager v && v.isAlive()) {
         return v;
      }

      List<Villager> near = level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(p.bell()).inflate(VILLAGE),
         v -> v.isAlive() && !v.isBaby());
      return near.stream().min(Comparator.<Villager>comparingInt(v -> v.getVillagerData().profession().unwrapKey()
            .map(k -> k.identifier().getPath().equals("carpenter") ? 0 : k.identifier().getPath().equals("mason") ? 1 : 2).orElse(2))
         .thenComparingDouble(v -> v.distanceToSqr(p.site().getX(), p.site().getY(), p.site().getZ()))).orElse(null);
   }

   static void done(Villager b) {
      BUILDERS.remove(b);
      if (b.getMainHandItem().is(Items.OAK_PLANKS)) {
         b.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
      }
   }

   /** Whether {@code v} is building a house just now, and how far along ("Building a new house (40%)"); null if not. */
   public static @Nullable String building(Villager v) {
      Project p = BUILDERS.get(v);
      if (p == null || !(v.level() instanceof ServerLevel level)) {
         return null;
      }

      Project now = saved(level).projects().stream().filter(q -> q.site().equals(p.site())).findFirst().orElse(null);
      if (now == null || !BUILD.equals(now.stage())) {
         BUILDERS.remove(v);
         return null;
      }

      int of = Math.max(1, plan(level, now).size());
      return "Building a new house (" + Math.min(99, now.placed() * 100 / of) + "%)";
   }

   // ---- the path

   /** Where the new house's door is (just outside it). */
   static BlockPos door(Project p) {
      BlockPos rel = StructureTemplate.calculateRelativePosition(new StructurePlaceSettings().setRotation(Rotation.values()[p.turns() & 3])
         .setRotationPivot(new BlockPos(4, 0, 4)), new BlockPos(0, 0, 4));
      return p.site().offset(-4, 0, -4).offset(rel);
   }

   /** Tests: where the door of the house last built for {@code bell} is (the block of its lower half). */
   public static BlockPos doorOf(ServerLevel level, BlockPos bell) {
      Project p = LAST.get(bell);
      return p == null ? BlockPos.ZERO : door(p).offset(
         StructureTemplate.calculateRelativePosition(new StructurePlaceSettings().setRotation(Rotation.values()[p.turns() & 3])
            .setRotationPivot(new BlockPos(4, 0, 4)), new BlockPos(1, 1, 4))
            .subtract(StructureTemplate.calculateRelativePosition(new StructurePlaceSettings().setRotation(Rotation.values()[p.turns() & 3])
               .setRotationPivot(new BlockPos(4, 0, 4)), new BlockPos(0, 0, 4))));
   }

   /** The last house built for each bell (tests). */
   static final Map<BlockPos, Project> LAST = new HashMap<>();

   /** A path from its door to the bell, by Moog's Paths' path finder, laid in the path type of the village's style. */
   static Project path(ServerLevel level, Project p) {
      BlockPos from = door(p);
      Identifier kind = Identifier.fromNamespaceAndPath("moogs_paths", switch (p.style()) {
         case "desert" -> "desert_highway";
         case "snowy" -> "snowy_trail";
         default -> "dirt_road";
      });
      PathType type = MoogsPathsDatapackRegistries.getPathType(level.registryAccess(), kind).orElse(null);
      int laid = 0;
      if (type != null) {
         try {
            // (the new house itself read as level ground: its roof is no cliff to path round)
            BlockPos site = p.site();
            PathFinder.HeightSampler height = (x, z) -> Math.abs(x - site.getX()) <= 4 && Math.abs(z - site.getZ()) <= 4 ? site.getY()
               : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            PathFinder.TerrainSampler terrain = (x, z) -> {
               int h = height.sampleAt(x, z);
               return PathFinder.terrain(h, !level.getBlockState(new BlockPos(x, h, z)).getFluidState().isEmpty());
            };
            int length = (int)Math.sqrt(from.distSqr(p.bell())) * 3 + 32;
            List<BlockPos> waypoints = PathFinder.findPathTo(from, p.bell().getX(), p.bell().getZ(), length, type, height, terrain, (x, z) -> true, true);
            if (waypoints.size() < 2) {
               // (no way found: straight there)
               waypoints = List.of(from, new BlockPos(p.bell().getX(), height.sampleAt(p.bell().getX(), p.bell().getZ()), p.bell().getZ()));
            }
            // (the ground along the way, as it was: what the road changes is what was laid)
            Map<Long, BlockState> before = new HashMap<>();
            for (BlockPos w : waypoints) {
               for (int dx = -2; dx <= 2; dx++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     int x = w.getX() + dx;
                     int z = w.getZ() + dz;
                     BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
                     before.putIfAbsent(top.asLong(), level.getBlockState(top));
                  }
               }
            }

            Set<Long> chunks = new HashSet<>();
            for (BlockPos w : waypoints) {
               for (int dx = -1; dx <= 1; dx++) {
                  for (int dz = -1; dz <= 1; dz++) {
                     chunks.add(net.minecraft.world.level.ChunkPos.pack((w.getX() >> 4) + dx, (w.getZ() >> 4) + dz));
                  }
               }
            }

            for (long c : chunks) {
               int cx = net.minecraft.world.level.ChunkPos.getX(c);
               int cz = net.minecraft.world.level.ChunkPos.getZ(c);
               if (!level.hasChunk(cx, cz)) {
                  continue;
               }

               LongOpenHashSet placed = PathRasteriser.rasteriseInChunk(level, waypoints, type, cx, cz, level.getRandom(), PlacementGuard.NONE, 3);
               PathRasteriser.settleDirtPaths(level, placed, 3);
            }

            for (Map.Entry<Long, BlockState> e : before.entrySet()) {
               if (level.getBlockState(BlockPos.of(e.getKey())) != e.getValue()) {
                  laid++;
               }
            }

            if (laid == 0) {
               // (a road this short can taper away to nothing at its two ends, or the way found wander: a plain path straight
               // from the door to the bell, then)
               laid = trodden(level, List.of(from, p.bell()));
            }
         } catch (RuntimeException e) {
            WildMinds.LOGGER.warn("Wild Minds: no path laid to the new house at {}: {}", p.site(), e.toString());
         }
      }

      LAID.put(p.site(), laid);
      LAST.put(p.bell(), p);
      return p.with(p.placed(), ARRIVE, p.builder());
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

   /** A newcomer walks in from beyond the new house, to take up the work. */
   static Project arrive(ServerLevel level, Project p) {
      BlockPos away = p.site().offset(p.site().getX() - p.bell().getX() > 0 ? 12 : -12, 0, p.site().getZ() - p.bell().getZ() > 0 ? 12 : -12);
      if (!level.isLoaded(away)) {
         away = p.site();
      }

      int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, away.getX(), away.getZ());
      Villager v = EntityTypes.VILLAGER.create(level, EntitySpawnReason.EVENT);
      if (v == null) {
         return null;
      }

      v.snapTo(away.getX() + 0.5, y, away.getZ() + 0.5, 0.0F, 0.0F);
      v.setVillagerData(v.getVillagerData().withType(level.registryAccess(), switch (p.style()) {
         case "desert" -> VillagerType.DESERT;
         case "savanna" -> VillagerType.SAVANNA;
         case "snowy" -> VillagerType.SNOW;
         case "taiga" -> VillagerType.TAIGA;
         default -> VillagerType.PLAINS;
      }));
      level.addFreshEntity(v);
      v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(door(p), 0.6F, 1));
      ARRIVED.put(p.site(), v.getUUID());
      say(level, v, pick(v, "Hello! I heard there's work here, and a house for me?", "Is this the village that needs a hand? I'm here!",
         "Good day! I've come to settle. Which way is my new house?"), 120);
      return null;
   }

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

   /** All projects of a world (tests, the village ledger). */
   public static List<Project> projects(ServerLevel level) {
      return saved(level).projects();
   }
}

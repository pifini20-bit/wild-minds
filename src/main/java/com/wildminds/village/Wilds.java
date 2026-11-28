package com.wildminds.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jspecify.annotations.Nullable;

/**
 * What lies about a settlement besides its houses, as the realm's pyramid has it: each settlement a landmark in its land
 * (standing stones, an obelisk, an old well) or a danger near it (a bandit camp out in the wild), and each town or city a
 * ruin further out, a tower fallen over a crypt where the dead are restless (a spawner, a chest of loot). All of the
 * library's pieces in the settlement's style, set down once the ground there is loaded.
 * <ul>
 * <li>A camp's bandits gather when a player comes near; with them all dead, the camp is cleared. A ruin is cleared when its
 * spawner is broken. The settlement hears of it and thinks the better of whoever did it.</li>
 * <li>Its people tell of them, asked ("any danger about?", "is there a ruin?", "what's to see around here?").</li>
 * </ul>
 */
public final class Wilds {
   /** One of them: whose, what (landmark, camp, ruin), the piece, where it was set down, its middle (a ruin's: its spawner). */
   public record Feature(UUID settlement, String kind, String piece, BlockPos origin, BlockPos centre, boolean cleared, List<UUID> guards) {
      static final Codec<Feature> CODEC = RecordCodecBuilder.create(i -> i.group(
         UUIDUtil.CODEC.fieldOf("settlement").forGetter(Feature::settlement),
         Codec.STRING.fieldOf("kind").forGetter(Feature::kind),
         Codec.STRING.fieldOf("piece").forGetter(Feature::piece),
         BlockPos.CODEC.fieldOf("origin").forGetter(Feature::origin),
         BlockPos.CODEC.fieldOf("centre").forGetter(Feature::centre),
         Codec.BOOL.fieldOf("cleared").forGetter(Feature::cleared),
         UUIDUtil.CODEC.listOf().optionalFieldOf("guards", List.of()).forGetter(Feature::guards)
      ).apply(i, Feature::new));

      Feature with(boolean cleared, List<UUID> guards) {
         return new Feature(this.settlement, this.kind, this.piece, this.origin, this.centre, cleared, List.copyOf(guards));
      }
   }

   public record Saved(List<Feature> features) {
      static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Feature.CODEC.listOf().optionalFieldOf("features", List.of()).forGetter(Saved::features)
      ).apply(i, Saved::new));
   }

   public static final AttachmentType<Saved> WILDS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "wilds"),
      b -> b.persistent(Saved.CODEC));
   /** Tests only: when set, only these settlements have landmarks, camps and ruins set down. */
   public static java.util.@Nullable Set<UUID> ONLY = null;
   /** Cleared (tests): by settlement, what. */
   public static final java.util.Map<UUID, String> CLEARED = new java.util.HashMap<>();

   private Wilds() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(WILDS);
   }

   public static boolean on() {
      return Config.get.villages.wilds && Realm.on() && Library.on();
   }

   public static Saved saved(ServerLevel level) {
      return level.getAttachedOrElse(WILDS, new Saved(List.of()));
   }

   static void save(ServerLevel level, List<Feature> features) {
      level.setAttached(WILDS, new Saved(List.copyOf(features)));
   }

   public static List<Feature> features(ServerLevel level) {
      return saved(level).features();
   }

   /** What a settlement has about it: a landmark, or a camp (about two in five); a ruin besides, for a town or a city. */
   public static List<String> wants(Realm.Settlement s) {
      List<String> out = new ArrayList<>();
      boolean danger = Math.floorMod(s.id().getLeastSignificantBits(), 5) < 2;
      out.add(danger ? Library.CAMP : Library.LANDMARK);
      if ("town".equals(s.rank()) || "city".equals(s.rank())) {
         out.add(Library.RUIN);
      }

      return out;
   }

   public static void tick(MinecraftServer server) {
      if (!on()) {
         return;
      }

      int t = server.getTickCount();
      ServerLevel level = server.overworld();
      if (t % 600 == 450) {
         for (Realm.Settlement s : Realm.settlements(level)) {
            if ((ONLY == null || ONLY.contains(s.id())) && Realm.live(level, s.bell())) {
               place(level, s);
            }
         }
      }

      if (t % 40 == 20) {
         guard(level);
      }
   }

   /** Whatever {@code s} lacks of its landmark, camp or ruin, set down where there is ground for it; how many were. */
   public static int place(ServerLevel level, Realm.Settlement s) {
      List<Feature> all = new ArrayList<>(features(level));
      int placed = 0;
      for (String kind : wants(s)) {
         if (all.stream().anyMatch(f -> f.settlement().equals(s.id()) && f.kind().equals(kind))) {
            continue;
         }

         String style = Routes.style(s.realm());
         List<Library.Entry> pieces = Library.every().stream().filter(e -> e.kind().equals(kind) && e.styles().contains(style)).toList();
         if (pieces.isEmpty()) {
            continue;
         }

         RandomSource r = RandomSource.create(s.id().getMostSignificantBits() ^ kind.hashCode());
         Library.Entry e = pieces.get(r.nextInt(pieces.size()));
         Feature f = setDown(level, s, kind, e, style, r);
         if (f != null) {
            all.add(f);
            placed++;
         }
      }

      if (placed > 0) {
         save(level, all);
      }

      return placed;
   }

   static @Nullable Feature setDown(ServerLevel level, Realm.Settlement s, String kind, Library.Entry e, String style, RandomSource r) {
      StructureTemplate t = level.getStructureManager().get(e.template(style)).orElse(null);
      if (t == null) {
         return null;
      }

      int land = Land.on() ? Land.reach(s) * 16 : 48;
      int near;
      int far;
      switch (kind) {
         case Library.LANDMARK -> {
            near = 18;
            far = Math.max(24, Math.min(40, land - 8));
         }
         case Library.CAMP -> {
            near = land + 24;
            far = land + 64;
         }
         default -> {
            near = land + 48;
            far = land + 112;
         }
      }

      var size = t.getSize();
      int start = r.nextInt(16);
      for (int d = near; d <= far; d += 6) {
         for (int k = 0; k < 16; k++) {
            double a = Math.PI * 2.0 * ((k + start) % 16) / 16.0;
            int cx = s.bell().getX() + (int)Math.round(Math.cos(a) * d);
            int cz = s.bell().getZ() + (int)Math.round(Math.sin(a) * d);
            BlockPos origin = site(level, s, kind, cx, cz, size, e.door().getY());
            if (origin == null) {
               continue;
            }

            StructurePlaceSettings settings = new StructurePlaceSettings();
            net.minecraft.world.level.levelgen.structure.BoundingBox box = t.getBoundingBox(settings, origin);
            int groundY = origin.getY() + e.door().getY();
            if (Blend.on()) {
               Blend.clear(level, box, groundY);
            }

            t.placeInWorld(level, origin, origin, settings, r, 2);
            if (Blend.on()) {
               // (settled into the land; not filled in under it where it has a crypt of its own)
               java.util.Set<Long> hollow = new java.util.HashSet<>();
               for (StructureTemplate.StructureBlockInfo b : ((com.finndog.moogs_structures.mixins.structures.TemplateAccessor)t)
                  .moogs_structures_getPalettes().getFirst().blocks()) {
                  if (b.pos().getY() < e.door().getY()) {
                     hollow.add(BlockPos.asLong(origin.getX() + b.pos().getX(), 0, origin.getZ() + b.pos().getZ()));
                  }
               }

               Blend.settle(level, box, groundY, switch (kind) {
                  case Library.CAMP -> Blend.Kind.CAMP;
                  case Library.RUIN -> Blend.Kind.RUIN;
                  default -> Blend.Kind.LANDMARK;
               }, hollow::contains, r);
            }
            BlockPos centre = new BlockPos(cx, origin.getY() + e.door().getY() + 1, cz);
            if (Library.RUIN.equals(kind)) {
               List<StructureTemplate.StructureBlockInfo> spawners = t.filterBlocks(origin, new StructurePlaceSettings(), Blocks.SPAWNER);
               if (!spawners.isEmpty()) {
                  centre = spawners.getFirst().pos().immutable();
               }
            }

            return new Feature(s.id(), kind, e.name(), origin, centre, false, List.of());
         }
      }

      return null;
   }

   /** Where a piece of {@code size} may be set down about ({@code cx}, {@code cz}): loaded, fairly level, dry, and in the land
    * it belongs to (a landmark in the settlement's, a camp or a ruin in nobody's); its origin, or null. */
   static @Nullable BlockPos site(ServerLevel level, Realm.Settlement s, String kind, int cx, int cz, net.minecraft.core.Vec3i size, int groundAt) {
      int x0 = cx - size.getX() / 2;
      int z0 = cz - size.getZ() / 2;
      int x1 = x0 + size.getX() - 1;
      int z1 = z0 + size.getZ() - 1;
      for (int x = (x0 - 1) >> 4; x <= (x1 + 1) >> 4; x++) {
         for (int z = (z0 - 1) >> 4; z <= (z1 + 1) >> 4; z++) {
            if (!level.hasChunk(x, z)) {
               return null;
            }
         }
      }

      int lo = Integer.MAX_VALUE;
      int hi = Integer.MIN_VALUE;
      for (int[] c : new int[][] {{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}, {cx, cz}}) {
         int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c[0], c[1]) - 1;
         BlockPos top = new BlockPos(c[0], y, c[1]);
         if (!level.getFluidState(top).isEmpty() || !level.getFluidState(top.above()).isEmpty()) {
            return null;
         }

         lo = Math.min(lo, y);
         hi = Math.max(hi, y);
      }

      if (hi - lo > (Blend.on() ? 5 : 3) || Math.abs(lo - s.bell().getY()) > 40 || lo - groundAt <= level.getMinY()) {
         // (too steep, too far up or down, or what it has below ground, a ruin's crypt, would be under the world)
         return null;
      }

      if (Land.on()) {
         Realm.Settlement there = Land.at(level, new BlockPos(cx, lo, cz));
         boolean mine = there != null && there.id().equals(s.id());
         if (Library.LANDMARK.equals(kind) ? !mine : there != null) {
            return null;
         }
      }

      if (Library.LANDMARK.equals(kind) && Growth.ground(level, cx, cz, lo) == Integer.MIN_VALUE) {
         return null;
      }

      return new BlockPos(x0, lo - groundAt, z0);
   }

   // ---- dangers

   /** Camps' bandits gather when a player comes near; camps and ruins are seen cleared. */
   static void guard(ServerLevel level) {
      List<Feature> all = new ArrayList<>(features(level));
      boolean changed = false;
      for (int i = 0; i < all.size(); i++) {
         Feature f = all.get(i);
         if (f.cleared() || Library.LANDMARK.equals(f.kind()) || !level.isPositionEntityTicking(f.centre())) {
            continue;
         }

         ServerPlayer near = null;
         for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && p.blockPosition().closerThan(f.centre(), 48.0) && (near == null || p.blockPosition().distSqr(f.centre())
               < near.blockPosition().distSqr(f.centre()))) {
               near = p;
            }
         }

         if (Library.RUIN.equals(f.kind())) {
            if (!level.getBlockState(f.centre()).is(Blocks.SPAWNER)) {
               all.set(i, f.with(true, List.of()));
               cleared(level, f, near, "The ruin near %s lies quiet now. Its people will hear who did it.");
               changed = true;
            }

            continue;
         }

         if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            // (no bandits in a peaceful world: the camp waits, neither manned nor cleared)
            continue;
         }

         if (f.guards().isEmpty()) {
            if (near != null) {
               all.set(i, f.with(false, gather(level, f)));
               changed = true;
            }

            continue;
         }

         boolean any = false;
         for (UUID id : f.guards()) {
            Entity e = level.getEntity(id);
            if (e != null && e.isAlive()) {
               any = true;
            }
         }

         if (!any) {
            all.set(i, f.with(true, List.of()));
            cleared(level, f, near, "The bandit camp near %s is cleared! Its people won't forget it.");
            changed = true;
         }
      }

      if (changed) {
         save(level, all);
      }
   }

   /** The camp's bandits, about its fire: three, and a fourth near a town. */
   static List<UUID> gather(ServerLevel level, Feature f) {
      Realm.Settlement s = Realm.byId(level, f.settlement());
      int n = s != null && ("town".equals(s.rank()) || "city".equals(s.rank())) ? 4 : 3;
      List<UUID> out = new ArrayList<>();
      for (int i = 0; i < n; i++) {
         Mob m = (i == 3 ? EntityTypes.VINDICATOR : EntityTypes.PILLAGER).create(level, EntitySpawnReason.STRUCTURE);
         if (m == null) {
            continue;
         }

         double a = Math.PI * 2.0 * i / n;
         m.snapTo(f.centre().getX() + 0.5 + Math.cos(a) * 3.0, f.centre().getY(), f.centre().getZ() + 0.5 + Math.sin(a) * 3.0, 0.0F, 0.0F);
         m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), EntitySpawnReason.STRUCTURE, null);
         m.setPersistenceRequired();
         level.addFreshEntity(m);
         out.add(m.getUUID());
      }

      return out;
   }

   static void cleared(ServerLevel level, Feature f, @Nullable ServerPlayer by, String said) {
      Realm.Settlement s = Realm.byId(level, f.settlement());
      CLEARED.put(f.settlement(), f.kind());
      if (s == null) {
         return;
      }

      Component news = Component.literal(said.formatted(s.name())).withStyle(ChatFormatting.GOLD);
      for (ServerPlayer p : level.players()) {
         if (p.blockPosition().closerThan(f.centre(), 128.0)) {
            p.sendSystemMessage(news);
         }
      }

      if (by != null) {
         for (Villager v : level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(s.bell()).inflate(Land.on() ? Land.reach(s) * 16 : 64, 48,
            Land.on() ? Land.reach(s) * 16 : 64), Villager::isAlive)) {
            v.getGossips().add(by.getUUID(), GossipType.MAJOR_POSITIVE, 10);
         }
      }
   }

   // ---- told of

   /** What {@code v} says, asked about what lies about its settlement; null if not asked. */
   public static @Nullable String heard(ServerLevel level, Villager v, String norm) {
      if (!on()) {
         return null;
      }

      String padded = " " + norm.trim() + " ";
      boolean danger = Realm.has(padded, "any danger", "anything dangerous", "is it safe", "bandits", "brigands", "any bandits", "monsters about",
         "a camp", "the camp", "dangers");
      boolean ruin = Realm.has(padded, "a ruin", "any ruins", "the ruin", "ruins", "a dungeon", "any dungeons", "dungeon", "a crypt");
      boolean sights = Realm.has(padded, "whats around here", "what is around here", "anything to see", "what is there to see", "whats to see",
         "a landmark", "any landmarks", "what lies about", "whats about");
      if (!danger && !ruin && !sights) {
         return null;
      }

      Realm.Settlement s = Realm.of(level, v);
      if (s == null) {
         return "Out here? I couldn't tell you.";
      }

      List<String> said = new ArrayList<>();
      for (Feature f : features(level)) {
         if (!f.settlement().equals(s.id())) {
            continue;
         }

         String where = "about " + Math.round(Math.sqrt(v.blockPosition().distSqr(f.centre())) / 10.0) * 10 + " blocks " + Land.direction(v.blockPosition(),
            f.centre());
         switch (f.kind()) {
            case Library.CAMP -> {
               if (danger || sights) {
                  said.add(f.cleared() ? "There was a bandit camp " + where + ", but someone cleared it out." : "There's a band of brigands camped " + where
                     + ". Mind yourself.");
               }
            }
            case Library.RUIN -> {
               if (ruin || danger || sights) {
                  said.add(f.cleared() ? "The old ruin " + where + " lies quiet now." : "There's a ruined tower " + where
                     + ". They say the dead walk beneath it, and there's treasure down there.");
               }
            }
            default -> {
               if (sights) {
                  Library.Entry e = Library.byName(f.piece());
                  String what = e == null ? "an old landmark" : e.title().substring(e.title().indexOf(' ') + 1);
                  said.add("You should see the " + what + " " + where + ".");
               }
            }
         }
      }

      if (said.isEmpty()) {
         return danger ? "Safe enough round here, I'd say." : ruin ? "No ruins I know of near here." : "Not much to see but the village, I'm afraid.";
      }

      return String.join(" ", said);
   }

   // ---- the World Engine's raids

   /** The camp of {@code s}, if it has one not yet cleared. */
   public static @Nullable Feature camp(ServerLevel level, Realm.Settlement s) {
      for (Feature f : features(level)) {
         if (f.settlement().equals(s.id()) && Library.CAMP.equals(f.kind()) && !f.cleared()) {
            return f;
         }
      }

      return null;
   }

   /** The camp whose middle is {@code centre}, if not yet cleared. */
   public static @Nullable Feature campAt(ServerLevel level, BlockPos centre) {
      for (Feature f : features(level)) {
         if (Library.CAMP.equals(f.kind()) && !f.cleared() && f.centre().equals(centre)) {
            return f;
         }
      }

      return null;
   }

   /**
    * The camp's bandits, alive and here, to march on its settlement (a raid): those gathered about its fire, or, if none
    * have gathered yet, gathered now. None in a peaceful world, or where the camp is not loaded.
    */
   public static List<Mob> raiders(ServerLevel level, Feature camp) {
      if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL || !level.isPositionEntityTicking(camp.centre())) {
         return List.of();
      }

      List<Feature> all = new ArrayList<>(features(level));
      int i = all.indexOf(camp);
      if (i < 0) {
         return List.of();
      }

      Feature f = all.get(i);
      if (f.guards().isEmpty()) {
         f = f.with(false, gather(level, f));
         all.set(i, f);
         save(level, all);
      }

      List<Mob> out = new ArrayList<>();
      for (UUID id : f.guards()) {
         if (level.getEntity(id) instanceof Mob m && m.isAlive()) {
            out.add(m);
         }
      }

      return out;
   }

   /**
    * {@code n} more bandits come to {@code camp} (a raid that wants more than sat about its fire), about its fire, and are
    * its own: the camp is cleared only once they too are dead. Those that came.
    */
   public static List<Mob> reinforce(ServerLevel level, @Nullable Feature camp, int n) {
      List<Feature> all = new ArrayList<>(features(level));
      int i = camp == null ? -1 : all.indexOf(camp);
      if (i < 0 || n <= 0 || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
         return List.of();
      }

      Feature f = all.get(i);
      List<Mob> came = new ArrayList<>();
      for (int k = 0; k < n; k++) {
         Mob m = (k % 3 == 2 ? EntityTypes.VINDICATOR : EntityTypes.PILLAGER).create(level, EntitySpawnReason.EVENT);
         if (m == null) {
            continue;
         }

         double a = Math.PI * 2.0 * (k + 0.5) / n;
         m.snapTo(f.centre().getX() + 0.5 + Math.cos(a) * 4.0, f.centre().getY(), f.centre().getZ() + 0.5 + Math.sin(a) * 4.0, 0.0F, 0.0F);
         m.finalizeSpawn(level, level.getCurrentDifficultyAt(m.blockPosition()), EntitySpawnReason.EVENT, null);
         m.setPersistenceRequired();
         level.addFreshEntity(m);
         came.add(m);
      }

      List<UUID> guards = new ArrayList<>(f.guards());
      came.forEach(m -> guards.add(m.getUUID()));
      all.set(i, f.with(f.cleared(), guards));
      save(level, all);
      return came;
   }

   /** Tests: every landmark, camp and ruin of the world forgotten (not unbuilt). */
   public static void forgetAll(ServerLevel level) {
      save(level, List.of());
      CLEARED.clear();
   }
}

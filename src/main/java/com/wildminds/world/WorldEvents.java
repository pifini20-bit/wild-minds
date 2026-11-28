package com.wildminds.world;

import com.wildminds.Config;
import com.wildminds.liveengine.FaunaMind;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.village.Land;
import com.wildminds.village.Realm;
import com.wildminds.village.Routes;
import com.wildminds.village.Wilds;
import com.wildminds.worldengine.Behavior;
import com.wildminds.worldengine.Drive;
import com.wildminds.worldengine.Drives;
import com.wildminds.worldengine.Representation;
import com.wildminds.worldengine.Trait;
import com.wildminds.worldengine.WorldMind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the world does for each of its drives (the World Engine's events, as the animals have their behaviours):
 * <ul>
 * <li>storm: the sky darkens and a storm breaks (thunder, in a wrathful world), for some minutes; the game's weather
 * carries it on;</li>
 * <li>raid: a bandit camp's bandits (gathered, if they were not) march on its settlement; those near are told, its people
 * cry out; they fight where they find its people; kill them all and the camp is cleared, as ever;</li>
 * <li>migration: a herd of the land's animals (wild horses on the plains, llamas in the hills and savannas, a wolf pack in
 * the forests and taiga, rabbits in the desert and snow) comes into sight and passes by, their minds (the Live Engine's)
 * keeping them a herd as they go; those still out of sight at its end have passed on;</li>
 * <li>star: a falling star streaks down out of the night sky and lands in untouched ground some way off, leaving a small
 * crater lined with blackstone and magma, star-iron (raw iron) at its heart and, now and then, gold or amethyst or
 * ancient debris;</li>
 * <li>harvest: the crops of the settlement come up fast, a stage at a time, its people delighted;</li>
 * <li>caravan: a caravan sets out on the road near someone (its walk and its coming in are the road's, as before).</li>
 * </ul>
 */
public final class WorldEvents {
   /** Animals passing through (a migration's): so known while they pass. */
   public static final String MIGRANT = "wildminds_migrant";

   private WorldEvents() {
   }

   /** Each event's behaviour, new (each world has its own: they keep what they are doing). */
   public static Map<String, Behavior> all() {
      Map<String, Behavior> b = new HashMap<>();
      b.put(Drives.STORM, new Storm());
      b.put(Drives.RAID, new Raid());
      b.put(Drives.MIGRATION, new Migration());
      b.put(Drives.STAR, new Star());
      b.put(Drives.HARVEST, new Harvest());
      b.put(Drives.CARAVAN, new Caravan());
      return b;
   }

   // ---- telling

   /** The players within {@code within} of {@code at} told {@code said} (if the settings would have them told). */
   static void tell(ServerLevel level, BlockPos at, double within, Component said) {
      if (!Config.get.world.announce) {
         return;
      }

      for (ServerPlayer p : level.players()) {
         if (p.blockPosition().closerThan(at, within)) {
            p.sendSystemMessage(said);
         }
      }
   }

   static Component quiet(String said) {
      return Component.literal(said).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
   }

   static Component loud(String said, ChatFormatting colour) {
      return Component.literal(said).withStyle(colour);
   }

   /** Said as English writes it: "southeast" as "south-east". */
   static String compass(BlockPos from, BlockPos to) {
      String d = Land.direction(from, to);
      return d.length() > 5 && (d.startsWith("north") || d.startsWith("south")) ? d.substring(0, 5) + "-" + d.substring(5) : d;
   }

   static @Nullable ServerPlayer player(WorldMind mind, @Nullable Representation r) {
      return r == null ? null : mind.level().getServer().getPlayerList().getPlayer(r.id());
   }

   /** The ground at ({@code x}, {@code z}): the top solid block, if it is loaded, dry and under the open sky; else null. */
   static @Nullable BlockPos ground(ServerLevel level, int x, int z) {
      if (!level.hasChunk(x >> 4, z >> 4)) {
         return null;
      }

      BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
      if (top.getY() <= level.getMinY() + 4 || !level.getFluidState(top).isEmpty() || !level.getFluidState(top.above()).isEmpty()
         || !level.getBlockState(top).isFaceSturdy(level, top, net.minecraft.core.Direction.UP) || !level.canSeeSky(top.above())) {
         return null;
      }

      return top;
   }

   // ---- storm

   static final class Storm implements Behavior {
      private long began;
      private boolean thunder;
      private boolean struck;

      @Override
      public boolean start(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         if (!level.getGameRules().get(GameRules.ADVANCE_WEATHER) || level.isRaining()) {
            return false;
         }

         float wrath = mind.trait(Trait.WRATH);
         RandomSource r = level.getRandom();
         int lasts = 3600 + (int)(6000.0F * wrath) + r.nextInt(2400);
         this.thunder = wrath > 0.35F || r.nextFloat() < 0.3F;
         this.began = mind.now();
         this.struck = false;
         level.getServer().setWeatherParameters(0, lasts, true, this.thunder);
         String said = this.thunder ? "Thunder rolls in from far off: a storm is breaking over the land." : "Dark clouds gather, and the rain begins.";
         BlockPos at = level.getRespawnData().pos();
         for (ServerPlayer p : level.players()) {
            at = p.blockPosition();
            if (Config.get.world.announce) {
               p.sendSystemMessage(quiet(said));
            }
         }

         mind.happened(Drives.STORM, null, at, said);
         return true;
      }

      @Override
      public void tick(WorldMind mind, Drive drive) {
         // (a thunderstorm opens with a stroke of lightning in the distance, near someone out under the sky: seen, harmless)
         if (!this.thunder || this.struck || mind.now() - this.began < 60L) {
            return;
         }

         this.struck = true;
         ServerLevel level = mind.level();
         List<ServerPlayer> out = level.players().stream().filter(p -> !p.isSpectator() && level.canSeeSky(p.blockPosition().above())).toList();
         if (out.isEmpty()) {
            return;
         }

         ServerPlayer p = out.get(level.getRandom().nextInt(out.size()));
         double a = level.getRandom().nextDouble() * Math.PI * 2.0;
         double d = 24.0 + level.getRandom().nextDouble() * 24.0;
         BlockPos g = ground(level, Mth.floor(p.getX() + Math.cos(a) * d), Mth.floor(p.getZ() + Math.sin(a) * d));
         LightningBolt bolt = g == null ? null : EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
         if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.snapTo(g.getX() + 0.5, g.getY() + 1, g.getZ() + 0.5);
            level.addFreshEntity(bolt);
         }
      }

      @Override
      public boolean over(WorldMind mind, Drive drive) {
         return mind.now() - this.began >= 200L;
      }
   }

   // ---- raid

   static final class Raid implements Behavior {
      private final List<UUID> raiders = new ArrayList<>();
      private BlockPos bell = BlockPos.ZERO;
      private BlockPos camp = BlockPos.ZERO;
      private long began;

      @Override
      public boolean start(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         Representation r = drive.subject();
         BlockPos site = r == null ? null : r.site(Drives.CAMP);
         Wilds.Feature f = site == null ? null : Wilds.campAt(level, site);
         Realm.Settlement s = f == null ? null : Realm.byId(level, f.settlement());
         if (s == null) {
            return false;
         }

         List<Mob> band = Wilds.raiders(level, f);
         if (band.isEmpty()) {
            return false;
         }

         this.raiders.clear();
         band.forEach(m -> this.raiders.add(m.getUUID()));
         this.bell = s.bell();
         this.camp = f.centre();
         this.began = mind.now();
         String from = compass(this.bell, this.camp);
         String said = "Bandits from the camp to the " + from + " are marching on " + s.name() + "!";
         tell(level, this.bell, 192.0, loud(said, ChatFormatting.RED));
         level.playSound(null, this.bell.getX() + 0.5, this.bell.getY() + 1.0, this.bell.getZ() + 0.5, SoundEvents.RAID_HORN, SoundSource.HOSTILE, 8.0F, 1.0F);
         Villager v = level.getNearestEntity(Villager.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat(), null,
            this.bell.getX(), this.bell.getY(), this.bell.getZ(), new AABB(this.bell).inflate(48.0));
         if (v != null) {
            Speech.force(v, Net.SHOUT, Component.literal(v.getRandom().nextBoolean() ? "Bandits! Bandits from the " + from + "!" : "To arms! The bandits are coming!"),
               80, 0);
         }

         mind.happened(Drives.RAID, r, this.bell, said);
         return true;
      }

      @Override
      public void tick(WorldMind mind, Drive drive) {
         if (mind.now() % 20L != 0L) {
            return;
         }

         for (Mob m : this.band(mind.level())) {
            // (one fighting is left to fight; the rest march on the bell)
            if (m.getTarget() != null && m.getTarget().isAlive()) {
               continue;
            }

            if (!m.blockPosition().closerThan(this.bell, 10.0)) {
               m.getNavigation().moveTo(this.bell.getX() + 0.5, this.bell.getY(), this.bell.getZ() + 0.5, 1.0);
            }
         }
      }

      List<Mob> band(ServerLevel level) {
         List<Mob> out = new ArrayList<>();
         for (UUID id : this.raiders) {
            if (level.getEntity(id) instanceof Mob m && m.isAlive()) {
               out.add(m);
            }
         }

         return out;
      }

      @Override
      public boolean over(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         return this.band(level).isEmpty() || mind.now() - this.began > 6000L
            || level.players().stream().noneMatch(p -> !p.isSpectator() && p.blockPosition().closerThan(this.bell, 192.0));
      }

      @Override
      public void stop(WorldMind mind, Drive drive) {
         // (those left fall back to their camp)
         for (Mob m : this.band(mind.level())) {
            m.getNavigation().moveTo(this.camp.getX() + 0.5, this.camp.getY(), this.camp.getZ() + 0.5, 1.0);
         }

         this.raiders.clear();
      }

      /** Tests: its bandits. */
      List<UUID> raiders() {
         return this.raiders;
      }
   }

   // ---- migration

   /** What passes through the land about {@code at}, and how many: by its biome. */
   record Herd(EntityType<? extends Mob> type, String said, int least, int most) {
   }

   static Herd herdFor(ServerLevel level, BlockPos at) {
      var biome = level.getBiome(at);
      if (biome.is(BiomeTags.IS_TAIGA) || biome.is(BiomeTags.IS_FOREST)) {
         return new Herd(EntityTypes.WOLF, "A pack of wolves", 3, 5);
      }

      if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL)) {
         return new Herd(EntityTypes.LLAMA, "A herd of llamas", 4, 6);
      }

      if (biome.is(BiomeTags.IS_SAVANNA)) {
         return level.getRandom().nextBoolean() ? new Herd(EntityTypes.LLAMA, "A herd of llamas", 4, 6)
            : new Herd(EntityTypes.HORSE, "A herd of wild horses", 4, 6);
      }

      if (biome.is(BiomeTags.HAS_VILLAGE_DESERT) || biome.is(BiomeTags.HAS_VILLAGE_SNOWY) || biome.is(BiomeTags.SPAWNS_SNOW_FOXES)) {
         return new Herd(EntityTypes.RABBIT, "A band of rabbits", 5, 8);
      }

      return new Herd(EntityTypes.HORSE, "A herd of wild horses", 4, 6);
   }

   static final class Migration implements Behavior {
      private final List<UUID> herd = new ArrayList<>();
      private Vec3 dest = Vec3.ZERO;
      private long began;

      @Override
      public boolean start(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         Representation r = drive.subject();
         ServerPlayer p = player(mind, r);
         if (p == null || !Config.get.animals.enabled) {
            return false;
         }

         RandomSource rand = level.getRandom();
         BlockPos from = null;
         double a = 0.0;
         for (int i = 0; i < 12 && from == null; i++) {
            a = rand.nextDouble() * Math.PI * 2.0;
            double d = 44.0 + rand.nextDouble() * 12.0;
            BlockPos g = ground(level, Mth.floor(p.getX() + Math.cos(a) * d), Mth.floor(p.getZ() + Math.sin(a) * d));
            if (g != null && level.isPositionEntityTicking(g) && (!Realm.on() || Realm.at(level, g) == null)) {
               from = g;
            }
         }

         if (from == null) {
            return false;
         }

         // (bound past them, to the far side: by them some sixteen blocks off, not through them)
         Vec3 across = new Vec3(-Math.cos(a), 0.0, -Math.sin(a));
         Vec3 side = new Vec3(-across.z, 0.0, across.x).scale(rand.nextBoolean() ? 16.0 : -16.0);
         this.dest = p.position().add(side).add(across.scale(56.0));
         Herd kind = herdFor(level, from);
         int n = kind.least() + rand.nextInt(kind.most() - kind.least() + 1);
         this.herd.clear();
         for (int i = 0; i < n; i++) {
            Mob m = kind.type().create(level, EntitySpawnReason.EVENT);
            if (m == null) {
               continue;
            }

            m.snapTo(from.getX() + 0.5 + rand.nextGaussian() * 2.0, from.getY() + 1, from.getZ() + 0.5 + rand.nextGaussian() * 2.0, rand.nextFloat() * 360.0F, 0.0F);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(from), EntitySpawnReason.EVENT, null);
            m.addTag(MIGRANT);
            level.addFreshEntity(m);
            this.herd.add(m.getUUID());
            FaunaMind fm = FaunaMind.of(m);
            if (fm != null) {
               fm.bound(this.dest);
            }
         }

         if (this.herd.isEmpty()) {
            return false;
         }

         this.began = mind.now();
         String said = kind.said() + " is passing, to the " + compass(p.blockPosition(), from) + ".";
         tell(level, p.blockPosition(), 96.0, quiet(said));
         mind.happened(Drives.MIGRATION, r, from, kind.said() + " passed by.");
         return true;
      }

      List<Mob> members(ServerLevel level) {
         List<Mob> out = new ArrayList<>();
         for (UUID id : this.herd) {
            if (level.getEntity(id) instanceof Mob m && m.isAlive()) {
               out.add(m);
            }
         }

         return out;
      }

      @Override
      public void tick(WorldMind mind, Drive drive) {
         if (mind.now() % 20L != 0L) {
            return;
         }

         // (its mind, given it as it came into the world, is bound there; one without a mind, its kind not in the settings, is walked there)
         for (Mob m : this.members(mind.level())) {
            FaunaMind fm = FaunaMind.of(m);
            if (fm != null) {
               if (fm.bound() == null) {
                  fm.bound(this.dest);
               }
            } else if (m instanceof PathfinderMob pm && pm.getNavigation().isDone()) {
               pm.getNavigation().moveTo(this.dest.x, this.dest.y, this.dest.z, 1.0);
            }
         }
      }

      @Override
      public boolean over(WorldMind mind, Drive drive) {
         List<Mob> left = this.members(mind.level());
         if (left.isEmpty() || mind.now() - this.began > 4800L) {
            return true;
         }

         Vec3 centre = Vec3.ZERO;
         for (Mob m : left) {
            centre = centre.add(m.position());
         }

         centre = centre.scale(1.0 / left.size());
         return centre.multiply(1.0, 0.0, 1.0).distanceTo(this.dest.multiply(1.0, 0.0, 1.0)) < 12.0;
      }

      @Override
      public void stop(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         for (Mob m : this.members(level)) {
            FaunaMind fm = FaunaMind.of(m);
            if (fm != null) {
               fm.bound(null);
            }

            m.removeTag(MIGRANT);
            // (one out of everyone's sight has passed on; one in sight stays, an animal like any other)
            boolean seen = level.players().stream().anyMatch(p -> !p.isSpectator() && p.distanceTo(m) < 40.0);
            if (!seen && !m.isLeashed() && !m.hasCustomName() && !(m instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame())
               && !(m instanceof net.minecraft.world.entity.animal.equine.AbstractHorse h && h.isTamed())) {
               m.discard();
            }
         }

         this.herd.clear();
      }

      /** Tests: the herd, and where it is bound. */
      List<UUID> herd() {
         return this.herd;
      }

      Vec3 dest() {
         return this.dest;
      }
   }

   // ---- falling star

   /** Ground no one has touched: its blocks (but air) are all of the land itself (earth, stone, sand, snow, plants). */
   static boolean natural(BlockState s) {
      return s.isAir() || s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(BlockTags.SNOW)
         || s.is(BlockTags.REPLACEABLE) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.SUBSTRATE_OVERWORLD)
         || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.SNOW_BLOCK);
   }

   static boolean untouched(ServerLevel level, BlockPos at, int r) {
      for (BlockPos q : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r))) {
         if (!natural(level.getBlockState(q)) || level.getBlockEntity(q) != null || !level.getFluidState(q).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   static final class Star implements Behavior {
      static final int FALL = 60;
      private BlockPos site = BlockPos.ZERO;
      private Vec3 from = Vec3.ZERO;
      private long began;
      private boolean landed;
      private @Nullable Representation about;

      @Override
      public boolean start(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         Representation r = drive.subject();
         ServerPlayer p = player(mind, r);
         if (p == null) {
            return false;
         }

         RandomSource rand = level.getRandom();
         BlockPos found = null;
         for (int i = 0; i < 16 && found == null; i++) {
            double a = rand.nextDouble() * Math.PI * 2.0;
            double d = 36.0 + rand.nextDouble() * 36.0;
            BlockPos g = ground(level, Mth.floor(p.getX() + Math.cos(a) * d), Mth.floor(p.getZ() + Math.sin(a) * d));
            if (g != null && (!Realm.on() || Realm.at(level, g) == null) && untouched(level, g, 4)) {
               found = g;
            }
         }

         if (found == null) {
            return false;
         }

         this.site = found;
         double a = rand.nextDouble() * Math.PI * 2.0;
         this.from = Vec3.atCenterOf(found).add(Math.cos(a) * 90.0, 110.0, Math.sin(a) * 90.0);
         this.began = mind.now();
         this.landed = false;
         this.about = r;
         tell(level, found, 256.0, quiet("A light streaks across the night sky..."));
         return true;
      }

      @Override
      public void tick(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         long t = mind.now() - this.began;
         if (t <= FALL) {
            Vec3 at = this.from.lerp(Vec3.atCenterOf(this.site), t / (double)FALL);
            show(level, ParticleTypes.END_ROD, at, 8, 0.4, 0.0);
            show(level, ParticleTypes.FIREWORK, at, 3, 0.2, 0.02);
         }

         if (t >= FALL && !this.landed) {
            this.land(mind);
         }

         if (this.landed && t % 10L == 0L) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.site.getX() + 0.5, this.site.getY() + 0.5, this.site.getZ() + 0.5, 2, 0.4, 0.2, 0.4, 0.01);
         }
      }

      /** Sent to everyone within 512 blocks (a falling star is seen from afar). */
      static void show(ServerLevel level, ParticleOptions what, Vec3 at, int count, double spread, double speed) {
         for (ServerPlayer p : level.players()) {
            level.sendParticles(p, what, true, true, at.x, at.y, at.z, count, spread, spread, spread, speed);
         }
      }

      void land(WorldMind mind) {
         this.landed = true;
         ServerLevel level = mind.level();
         RandomSource rand = level.getRandom();
         BlockPos heart = this.site;
         if (Config.get.world.craters && untouched(level, this.site, 3)) {
            // a bowl three across each way, lined with blackstone, magma and a little obsidian
            for (int dx = -3; dx <= 3; dx++) {
               for (int dz = -3; dz <= 3; dz++) {
                  int d2 = dx * dx + dz * dz;
                  if (d2 > 10) {
                     continue;
                  }

                  int depth = (int)Math.floor(Math.sqrt(10 - d2) * 0.7);
                  BlockPos col = this.site.offset(dx, 0, dz);
                  for (int y = -depth + 1; y <= 3; y++) {
                     level.setBlock(col.above(y), Blocks.AIR.defaultBlockState(), 3);
                  }

                  float roll = rand.nextFloat();
                  BlockState lining = roll < 0.15F ? Blocks.OBSIDIAN.defaultBlockState() : roll < 0.45F ? Blocks.MAGMA_BLOCK.defaultBlockState()
                     : Blocks.BLACKSTONE.defaultBlockState();
                  level.setBlock(col.below(depth), lining, 3);
               }
            }

            heart = this.site.below((int)Math.floor(Math.sqrt(10) * 0.7));
            level.setBlock(heart.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
         } else {
            heart = this.site.above();
         }

         // star-iron at its heart; now and then a richer find beside it
         level.setBlock(heart, Blocks.RAW_IRON_BLOCK.defaultBlockState(), 3);
         float luck = rand.nextFloat() * (1.5F - 0.5F * mind.trait(Trait.WHIMSY));
         BlockPos beside = heart.relative(net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(rand));
         if (luck < 0.08F) {
            level.setBlock(beside, Blocks.ANCIENT_DEBRIS.defaultBlockState(), 3);
         } else if (luck < 0.35F) {
            level.setBlock(beside, Blocks.RAW_GOLD_BLOCK.defaultBlockState(), 3);
         } else if (luck < 0.55F && level.getBlockState(beside.above()).isAir()) {
            level.setBlock(beside.above(), Blocks.AMETHYST_CLUSTER.defaultBlockState(), 3);
         }

         Vec3 c = Vec3.atCenterOf(this.site);
         show(level, ParticleTypes.EXPLOSION_EMITTER, c, 1, 0.0, 0.0);
         show(level, ParticleTypes.LAVA, c, 20, 1.0, 0.0);
         level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.AMBIENT, 6.0F, 0.6F);
         for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(this.site, 256.0)) {
               if (!p.blockPosition().closerThan(this.site, 96.0)) {
                  level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundSource.AMBIENT, 1.0F, 0.7F);
               }

               if (Config.get.world.announce) {
                  p.sendSystemMessage(loud("...and falls to earth, to the " + compass(p.blockPosition(), this.site) + "!", ChatFormatting.AQUA));
               }
            }
         }

         mind.happened(Drives.STAR, this.about, this.site, "A falling star came down.");
      }

      @Override
      public boolean over(WorldMind mind, Drive drive) {
         return this.landed && mind.now() - this.began >= 300L;
      }

      @Override
      public void stop(WorldMind mind, Drive drive) {
         if (!this.landed) {
            this.land(mind);
         }
      }

      /** Tests: where it lands. */
      BlockPos site() {
         return this.site;
      }
   }

   // ---- harvest

   static final class Harvest implements Behavior {
      static final int REACH = 48;
      private final List<BlockPos> crops = new ArrayList<>();
      private long began;

      @Override
      public boolean start(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         Representation r = drive.subject();
         BlockPos bell = r == null ? null : r.site(Drives.BELL);
         if (bell == null) {
            return false;
         }

         this.crops.clear();
         for (int x = bell.getX() - REACH; x <= bell.getX() + REACH; x++) {
            for (int z = bell.getZ() - REACH; z <= bell.getZ() + REACH; z++) {
               if (!level.hasChunk(x >> 4, z >> 4)) {
                  continue;
               }

               // (crops in the open: the top of the column)
               BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
               BlockState s = level.getBlockState(top);
               if (s.getBlock() instanceof CropBlock c && !c.isMaxAge(s) && Math.abs(top.getY() - bell.getY()) <= 24) {
                  this.crops.add(top);
               }
            }
         }

         if (this.crops.isEmpty()) {
            return false;
         }

         this.began = mind.now();
         String name = r.settlementName().isEmpty() ? "the village" : r.settlementName();
         String said = "The land is kind to " + name + ": its crops are coming up fast.";
         tell(level, bell, 128.0, loud(said, ChatFormatting.GREEN));
         Villager v = level.getNearestEntity(Villager.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat(), null, bell.getX(),
            bell.getY(), bell.getZ(), new AABB(bell).inflate(48.0));
         if (v != null) {
            Speech.force(v, Net.SHOUT, Component.literal(v.getRandom().nextBoolean() ? "Look at the fields! What a harvest!" : "The crops! They're coming up before our eyes!"),
               80, 0);
         }

         mind.happened(Drives.HARVEST, r, bell, said);
         return true;
      }

      @Override
      public void tick(WorldMind mind, Drive drive) {
         if (mind.now() % 5L != 0L || this.crops.isEmpty()) {
            return;
         }

         ServerLevel level = mind.level();
         for (int i = 0; i < 4 && !this.crops.isEmpty(); i++) {
            int k = level.getRandom().nextInt(this.crops.size());
            BlockPos at = this.crops.get(k);
            BlockState s = level.getBlockState(at);
            if (!(s.getBlock() instanceof CropBlock c) || c.isMaxAge(s)) {
               this.crops.remove(k);
               continue;
            }

            BlockState grown = c.getStateForAge(c.getAge(s) + 1);
            level.setBlock(at, grown, 2);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.0);
            if (c.isMaxAge(grown)) {
               this.crops.remove(k);
            }
         }
      }

      @Override
      public boolean over(WorldMind mind, Drive drive) {
         return this.crops.isEmpty() || mind.now() - this.began > 1200L;
      }
   }

   // ---- caravan

   static final class Caravan implements Behavior {
      @Override
      public boolean start(WorldMind mind, Drive drive) {
         ServerLevel level = mind.level();
         Representation r = drive.subject();
         if (r == null || !Routes.on()) {
            return false;
         }

         Routes.Near road = Routes.nearRoad(level, r.pos(), 112.0);
         if (road == null) {
            return false;
         }

         Entity m = Routes.setOutNear(level, road.route(), r.pos());
         if (m == null) {
            return false;
         }

         Realm.Settlement a = Realm.byId(level, road.route().from());
         Realm.Settlement b = Realm.byId(level, road.route().to());
         mind.happened(Drives.CARAVAN, r, road.at(), "A caravan set out on the road" + (a == null || b == null ? "." : " between " + a.name() + " and " + b.name() + "."));
         return true;
      }

      @Override
      public void tick(WorldMind mind, Drive drive) {
      }

      @Override
      public boolean over(WorldMind mind, Drive drive) {
         return true;
      }
   }
}

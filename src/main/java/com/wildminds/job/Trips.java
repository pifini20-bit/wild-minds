package com.wildminds.job;

import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Trips out from the workstation for the village's supplies. The shepherd goes to a sheep about its loom with wool to
 * give and shears it. The miner goes to ore lying open near the village (in a cave's mouth, a cliff, a ravine, on the
 * ground) and digs it out, a block at a time: only ore that lies in the rock as the world made it (set in stone, not
 * in anything built), that it can stand by in the open; ore it cannot get to it leaves for good.
 */
public final class Trips {
   /** How far from its workstation a shepherd looks for sheep, a miner for ore (blocks). */
   static final int PASTURE = 16;
   static final int DIGGINGS = 24;
   /** Ticks a miner works at a block of ore before it comes out. */
   static final int DIG = 40;
   static final int MOST_ORE = 6;

   /** A vein of ore to dig: where to stand, the ore in reach of it (nearest first), and what it gives. */
   public record Vein(BlockPos stand, List<BlockPos> ore, Supplies.Supply supply) {
   }

   private Trips() {
   }

   // ---- the shepherd's sheep

   /** The nearest sheep about {@code site} with wool to give; null if none. */
   static @Nullable Sheep sheep(ServerLevel level, BlockPos site) {
      if (!Config.get.jobs.trips) {
         return null;
      }

      return level.getEntitiesOfClass(Sheep.class, new AABB(site).inflate(PASTURE), s -> s.isAlive() && s.readyForShearing())
         .stream().min(Comparator.comparingDouble(s -> s.distanceToSqr(site.getX(), site.getY(), site.getZ()))).orElse(null);
   }

   /** A shepherd at its sheep: goes to it, and shears it; the wool is the village's. */
   static void shear(ServerLevel level, Villager v, Work w) {
      Sheep sheep = w.sheep;
      if (sheep == null || !sheep.isAlive() || !sheep.readyForShearing() || level.getGameTime() - w.since > 600L) {
         done(v, w);
         return;
      }

      Workshop.hold(v, new ItemStack(Items.SHEARS));
      if (v.distanceTo(sheep) > 2.0) {
         if (level.getGameTime() % 20L == 0L || !v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(sheep, false), 0.55F, 1));
         }

         return;
      }

      v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(sheep, true));
      v.swing(InteractionHand.MAIN_HAND);
      level.playSound(null, sheep, SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1.0F, 1.0F);
      sheep.setSheared(true);
      int wool = 1 + v.getRandom().nextInt(3);
      w.carry.merge(Supplies.Supply.WOOL.key(), wool, (a, b) -> Math.min(64, a + b));
      Practice.did(level, v, "shearing", 0.9F, null);
      w.save();
      if (v.getRandom().nextInt(3) == 0) {
         Speech.say(v, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(v.getRandom(), "There, nice and cool now.", "Good wool, this one.",
            "Hold still... there!")), 60);
      }

      done(v, w);
   }

   // ---- the miner's ore

   private static final TagKey<Block> COAL = tag("coal_ores");
   private static final TagKey<Block> COPPER = tag("copper_ores");
   private static final TagKey<Block> REDSTONE = tag("redstone_ores");
   private static final TagKey<Block> LAPIS = tag("lapis_ores");
   private static final TagKey<Block> DIAMOND = tag("diamond_ores");

   private static TagKey<Block> tag(String name) {
      return TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace(name));
   }

   /** What a block of ore gives the village, of {@code s}; 0 if it is not ore of it. */
   static int oreYield(BlockState state, Supplies.Supply s) {
      return switch (s) {
         case IRON -> state.is(BlockTags.IRON_ORES) ? 1 : 0;
         case COAL -> state.is(COAL) ? 2 : 0;
         case COPPER -> state.is(COPPER) ? 2 : 0;
         case GOLD -> state.is(BlockTags.GOLD_ORES) ? 1 : 0;
         case REDSTONE -> state.is(REDSTONE) ? 4 : 0;
         case LAPIS -> state.is(LAPIS) ? 5 : 0;
         case DIAMOND -> state.is(DIAMOND) ? 1 : 0;
         default -> 0;
      };
   }

   /**
    * The nearest open vein of {@code s} near {@code site} that {@code v} has not given up on: ore set in the rock as
    * the world made it, beside open air it can stand in; null if none.
    */
   static @Nullable Vein find(ServerLevel level, BlockPos site, Supplies.Supply s, Set<BlockPos> given) {
      if (!Config.get.jobs.trips) {
         return null;
      }

      BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
      Vein best = null;
      double bestD = Double.MAX_VALUE;
      for (int dy = -16; dy <= 8; dy++) {
         for (int dx = -DIGGINGS; dx <= DIGGINGS; dx++) {
            for (int dz = -DIGGINGS; dz <= DIGGINGS; dz++) {
               m.set(site.getX() + dx, site.getY() + dy, site.getZ() + dz);
               if (!level.isLoaded(m)) {
                  continue;
               }

               BlockState state = level.getBlockState(m);
               if (oreYield(state, s) <= 0 || given.contains(m)) {
                  continue;
               }

               double d = m.distSqr(site);
               if (d >= bestD) {
                  continue;
               }

               BlockPos ore = m.immutable();
               BlockPos stand = natural(level, ore) ? standBy(level, ore) : null;
               if (stand != null) {
                  best = new Vein(stand, vein(level, ore, stand, state.getBlock()), s);
                  bestD = d;
               }
            }
         }
      }

      return best;
   }

   /** Whether {@code ore} lies in the rock as the world made it (at least two sides of it the land's own stone). */
   static boolean natural(ServerLevel level, BlockPos ore) {
      int rock = 0;
      for (Direction d : Direction.values()) {
         BlockState n = level.getBlockState(ore.relative(d));
         if (n.is(BlockTags.BASE_STONE_OVERWORLD)) {
            rock++;
         } else if (n.is(BlockTags.PLANKS) || n.is(BlockTags.LOGS) || n.is(BlockTags.WOOL) || n.is(BlockTags.DOORS)) {
            return false;
         }
      }

      return rock >= 2;
   }

   /** Where to stand to dig {@code ore}: open air beside it, with ground underfoot and room overhead; null if none. */
   static @Nullable BlockPos standBy(ServerLevel level, BlockPos ore) {
      for (Direction d : Direction.values()) {
         BlockPos open = ore.relative(d);
         if (!level.getBlockState(open).isAir()) {
            continue;
         }

         for (BlockPos feet : new BlockPos[]{open, open.below(), open.below(2)}) {
            if (level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
               && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP) && feet.distSqr(ore) <= 9.0) {
               return feet;
            }
         }
      }

      return null;
   }

   /** The ore of {@code kind} joined to {@code ore}, within reach of {@code stand}, nearest first. */
   static List<BlockPos> vein(ServerLevel level, BlockPos ore, BlockPos stand, Block kind) {
      List<BlockPos> out = new ArrayList<>();
      Set<BlockPos> seen = new HashSet<>();
      Deque<BlockPos> todo = new ArrayDeque<>();
      todo.add(ore);
      seen.add(ore);
      while (!todo.isEmpty() && out.size() < MOST_ORE) {
         BlockPos p = todo.poll();
         out.add(p);
         for (Direction d : Direction.values()) {
            BlockPos q = p.relative(d);
            if (!seen.contains(q) && level.getBlockState(q).is(kind) && q.distSqr(stand) <= 16.0) {
               seen.add(q);
               todo.add(q);
            }
         }
      }

      out.sort(Comparator.comparingDouble(p -> p.distSqr(stand)));
      return out;
   }

   /** A miner at its vein: goes to it, digs each block of ore in reach (the ore is the village's), and goes home. */
   static void dig(ServerLevel level, Villager v, Work w) {
      Vein vein = w.vein;
      if (vein == null || level.getGameTime() - w.since > 1600L) {
         if (vein != null) {
            // (it could not get there, or it took too long: it leaves this one be)
            w.given.addAll(vein.ore());
         }

         done(v, w);
         return;
      }

      Workshop.hold(v, new ItemStack(Items.IRON_PICKAXE));
      double dx = vein.stand().getX() + 0.5 - v.getX();
      double dz = vein.stand().getZ() + 0.5 - v.getZ();
      if (dx * dx + dz * dz > 1.6 * 1.6 || Math.abs(vein.stand().getY() - v.getY()) > 1.2) {
         if (level.getGameTime() % 20L == 0L || !v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(vein.stand(), 0.55F, 0));
         }

         return;
      }

      v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      v.getNavigation().stop();
      // the next block of ore still there
      while (w.oreAt < vein.ore().size() && oreYield(level.getBlockState(vein.ore().get(w.oreAt)), vein.supply()) <= 0) {
         w.oreAt++;
         w.chop = 0;
      }

      if (w.oreAt >= vein.ore().size()) {
         done(v, w);
         return;
      }

      BlockPos ore = vein.ore().get(w.oreAt);
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(ore));
      w.chop++;
      if (w.chop % 8 == 0) {
         v.swing(InteractionHand.MAIN_HAND);
         level.playSound(null, ore, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.9F, 0.8F + v.getRandom().nextFloat() * 0.3F);
         level.destroyBlockProgress(v.getId(), ore, Math.min(9, w.chop * 10 / DIG));
      }

      if (w.chop >= DIG) {
         int got = oreYield(level.getBlockState(ore), vein.supply());
         level.destroyBlockProgress(v.getId(), ore, -1);
         level.destroyBlock(ore, false);
         w.carry.merge(vein.supply().key(), got, (a, b) -> Math.min(64, a + b));
         Practice.did(level, v, "dig:" + vein.supply().key(), 0.8F + vein.supply().level * 0.4F, null);
         w.oreAt++;
         w.chop = 0;
         w.save();
         if (w.oreAt == 1) {
            Speech.say(v, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(v.getRandom(), "A good seam, this!", "There's " + vein.supply().said + " here!",
               "Look at that shine.")), 60);
         }
      }
   }

   /** A trip over: back to the workstation. */
   static void done(Villager v, Work w) {
      if (w.vein != null && w.chop > 0 && w.oreAt < w.vein.ore().size() && v.level() instanceof ServerLevel level) {
         level.destroyBlockProgress(v.getId(), w.vein.ore().get(w.oreAt), -1);
      }

      w.task = Work.Task.CRAFT;
      w.sheep = null;
      w.vein = null;
      w.oreAt = 0;
      w.chop = 0;
      Workshop.letGo(v);
   }
}

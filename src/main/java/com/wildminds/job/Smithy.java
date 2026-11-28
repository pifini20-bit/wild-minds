package com.wildminds.job;

import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/**
 * Workshops that grow: a villager whose work calls for a station its workshop lacks (a smith with no furnace, anvil or
 * water by its workstation; a baker with no table) puts one in, in a village (one with a bell). It finds a spot near
 * its workstation (on firm ground, against a wall if it can, never on a road or by a door), and builds it there from the
 * materials it has been brought: stone for a furnace, iron for an anvil or a cauldron, wood for a table or a barrel.
 * Short of them, it asks its village's miner or lumberjack for them (they bring them as they would anything else), and
 * builds once it has them. Its workshop's work then goes as it should, quicker and better.
 */
public final class Smithy {
   /** How long it is at building one (ticks), and how long before it looks again (after building, soon). */
   static final int WORK = 60;
   static final long LOOK = 1200L;

   private Smithy() {
   }

   public static boolean on() {
      return Config.get.villages.smithies && Workshop.steps();
   }

   /** What it builds for {@code at}, or null if it builds none (its workstation is that station itself). */
   static @Nullable Block block(Steps.Station at) {
      return switch (at) {
         case HEAT -> Blocks.FURNACE;
         case ANVIL -> Blocks.ANVIL;
         case WATER -> Blocks.WATER_CAULDRON;
         case CAULDRON -> Blocks.CAULDRON;
         case TABLE -> Blocks.CRAFTING_TABLE;
         case GRINDSTONE -> Blocks.GRINDSTONE;
         case LECTERN -> Blocks.LECTERN;
         case LOOM -> Blocks.LOOM;
         case BARREL -> Blocks.BARREL;
         case STONECUTTER -> Blocks.STONECUTTER;
         default -> null;
      };
   }

   /** What it takes, of the materials a village's suppliers bring. */
   static Map<Supplies.Supply, Integer> cost(Steps.Station at) {
      Map<Supplies.Supply, Integer> out = new EnumMap<>(Supplies.Supply.class);
      switch (at) {
         case HEAT -> out.put(Supplies.Supply.STONE, 8);
         case ANVIL -> out.put(Supplies.Supply.IRON, 6);
         case WATER, CAULDRON -> out.put(Supplies.Supply.IRON, 4);
         case TABLE, LOOM -> out.put(Supplies.Supply.WOOD, 4);
         case BARREL, LECTERN -> out.put(Supplies.Supply.WOOD, 6);
         case GRINDSTONE -> {
            out.put(Supplies.Supply.STONE, 2);
            out.put(Supplies.Supply.WOOD, 2);
         }
         case STONECUTTER -> {
            out.put(Supplies.Supply.STONE, 3);
            out.put(Supplies.Supply.IRON, 1);
         }
         default -> {
         }
      }

      return out;
   }

   /** Whether {@code v}'s workstation is in a village: a bell (its meeting place) within 64 blocks. */
   static boolean village(ServerLevel level, Villager v, BlockPos site) {
      return v.getBrain().getMemory(MemoryModuleType.MEETING_POINT).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos)
         .filter(bell -> bell.closerThan(site, 64.0)).isPresent()
         || level.getPoiManager().findClosest(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.MEETING), p -> Math.abs(p.getY() - site.getY()) <= 3,
            site, 64, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).isPresent();
   }

   /**
    * Whether {@code v} sets about putting in a station its workshop at {@code site} lacks (now and then it looks): true if
    * it does (its task now). Short of the materials for it, it asks for them instead.
    */
   static boolean plan(ServerLevel level, Villager v, BlockPos site, Work w) {
      long now = level.getGameTime();
      if (!on() || now - w.buildLooked < LOOK) {
         return false;
      }

      w.buildLooked = now;
      Products.Trade trade = Products.of(v);
      if (trade == null || !village(level, v, site)) {
         return false;
      }

      w.wish.clear();
      for (Steps.Station st : Steps.missing(level, v, site, trade)) {
         Block block = block(st);
         if (block == null) {
            continue;
         }

         BlockPos spot = spot(level, site);
         if (spot == null) {
            return false;
         }

         Map<Supplies.Supply, Integer> cost = cost(st);
         if (Supplies.on()) {
            boolean enough = true;
            for (Map.Entry<Supplies.Supply, Integer> e : cost.entrySet()) {
               if (Supplies.have(v, e.getKey()) < e.getValue()) {
                  enough = false;
                  // (asked for: its supplier brings it with the rest)
                  w.wish.merge(e.getKey().key(), e.getValue(), Integer::sum);
               }
            }

            if (!enough) {
               return false;
            }
         }

         w.task = Work.Task.BUILD;
         w.building = st;
         w.buildAt = spot;
         w.built = 0;
         w.since = now;
         String what = new ItemStack(block).getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
         Speech.say(v, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(v.getRandom(), "This workshop wants " + Products.article(what) + " " + what
            + ". I'll put one in.", "No " + what + " here. Time I built one.", "Right, " + Products.article(what) + " " + what + " by the bench. Won't be long.")), 70);
         return true;
      }

      return false;
   }

   /** A spot near {@code site} for a station: firm ground, room, off any road and away from doors; against a wall if it can be. */
   static @Nullable BlockPos spot(ServerLevel level, BlockPos site) {
      BlockPos best = null;
      int bestScore = Integer.MIN_VALUE;
      for (BlockPos p : BlockPos.betweenClosed(site.offset(-3, -1, -3), site.offset(3, 1, 3))) {
         int d = Math.max(Math.abs(p.getX() - site.getX()), Math.abs(p.getZ() - site.getZ()));
         if (d < 2 || !fits(level, p)) {
            continue;
         }

         int walls = 0;
         for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockState n = level.getBlockState(p.relative(dir));
            if (n.isSolidRender()) {
               walls++;
            }
         }

         int score = walls * 4 - d * 2 - Math.abs(p.getY() - site.getY()) * 3;
         if (score > bestScore) {
            bestScore = score;
            best = p.immutable();
         }
      }

      return best;
   }

   /** Whether a station can stand at {@code p}: empty (or grass, flowers), on firm ground that is no road, with no door by it. */
   static boolean fits(ServerLevel level, BlockPos p) {
      BlockState at = level.getBlockState(p);
      if (!(at.isAir() || at.canBeReplaced()) || !at.getFluidState().isEmpty() || !level.getBlockState(p.above()).isAir()) {
         return false;
      }

      BlockState below = level.getBlockState(p.below());
      if (!below.isFaceSturdy(level, p.below(), Direction.UP) || below.is(Blocks.DIRT_PATH) || below.is(Blocks.FARMLAND)) {
         return false;
      }

      for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 1, 1))) {
         if (level.getBlockState(q).getBlock() instanceof DoorBlock || level.getBlockState(q).is(Blocks.BELL)) {
            return false;
         }
      }

      // (its own spot clear of the station's neighbours' standing room: the cell beside it toward the open stays walkable)
      return true;
   }

   /** {@code v} at its building: to the spot, a while at it, and there it stands. */
   static void build(ServerLevel level, Villager v, Work w) {
      BlockPos at = w.buildAt;
      Steps.Station st = w.building;
      Block block = st == null ? null : block(st);
      if (at == null || block == null || level.getGameTime() - w.since > 900L) {
         stop(v, w);
         return;
      }

      double dx = at.getX() + 0.5 - v.getX();
      double dz = at.getZ() + 0.5 - v.getZ();
      if (dx * dx + dz * dz > 2.6 * 2.6 || Math.abs(at.getY() - v.getY()) > 2.0) {
         if (level.getGameTime() % 20L == 0L || !v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(at, 0.55F, 1));
         }

         return;
      }

      v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      v.getNavigation().stop();
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(at));
      Workshop.hold(v, new ItemStack(block));
      if (++w.built % 10 == 0) {
         v.swing(InteractionHand.MAIN_HAND);
         level.playSound(null, at, block.defaultBlockState().getSoundType().getHitSound(), SoundSource.BLOCKS, 0.8F, 0.9F);
      }

      if (w.built < WORK) {
         return;
      }

      if (!fits(level, at)) {
         // (something got in the way meanwhile: another spot, soon)
         stop(v, w);
         w.buildLooked = level.getGameTime() - LOOK + 100L;
         return;
      }

      BlockPos site = Workshop.site(level, v);
      Direction facing = site == null ? Direction.NORTH : Direction.getApproximateNearest(site.getX() - at.getX(), 0, site.getZ() - at.getZ());
      if (facing.getAxis().isVertical()) {
         facing = Direction.NORTH;
      }

      // (nobody where it goes: whoever stands there, the builder too, steps aside first, never built into it)
      stepAside(level, at);
      level.setBlock(at, state(block, facing), 3);
      level.playSound(null, at, block.defaultBlockState().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.9F);
      level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 8, 0.4, 0.3, 0.4,
         0.0);
      if (Supplies.on()) {
         cost(st).forEach((s, n) -> Supplies.use(v, s, n));
      }

      String what = new ItemStack(block).getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
      Speech.force(v, Net.SPEECH, Component.literal(Workshop.ChatLines.pick(v.getRandom(), "There! A proper " + what + " at last.",
         "That's better. Now we'll see some real work.", "Done. Every workshop needs " + Products.article(what) + " " + what + ".")), 70, 0);
      Practice.did(level, v, "station:" + st.name().toLowerCase(java.util.Locale.ROOT), 2.0F, null);
      Steps.forget(v);
      stop(v, w);
      // (anything more it lacks: looked for again straight away)
      w.buildLooked = level.getGameTime() - LOOK - 1L;
      w.save();
   }

   /** Whoever stands at {@code at} (a villager, an animal, a player) moved to a free place beside it: room to stand, firm below. */
   static void stepAside(ServerLevel level, BlockPos at) {
      for (net.minecraft.world.entity.LivingEntity e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
         new net.minecraft.world.phys.AABB(at), net.minecraft.world.entity.LivingEntity::isAlive)) {
         BlockPos to = null;
         for (int r = 1; r <= 3 && to == null; r++) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
               BlockPos p = at.relative(d, r);
               if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                  && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) {
                  to = p;
                  break;
               }
            }
         }

         if (to != null) {
            e.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
         }
      }
   }

   static void stop(Villager v, Work w) {
      w.task = Work.Task.CRAFT;
      w.building = null;
      w.buildAt = null;
      w.built = 0;
      Workshop.letGo(v);
   }

   /** {@code block} as it stands, facing {@code facing} (toward the workstation) where it faces at all. */
   static BlockState state(Block block, Direction facing) {
      BlockState s = block.defaultBlockState();
      if (block == Blocks.WATER_CAULDRON) {
         return s.setValue(LayeredCauldronBlock.LEVEL, 3);
      }

      if (block == Blocks.GRINDSTONE) {
         return s.setValue(GrindstoneBlock.FACE, AttachFace.FLOOR).setValue(GrindstoneBlock.FACING, facing);
      }

      if (block == Blocks.ANVIL) {
         return s.setValue(AnvilBlock.FACING, facing.getClockWise());
      }

      if (s.hasProperty(HorizontalDirectionalBlock.FACING)) {
         return s.setValue(HorizontalDirectionalBlock.FACING, facing);
      }

      if (s.hasProperty(BlockStateProperties.FACING)) {
         return s.setValue(BlockStateProperties.FACING, Direction.UP);
      }

      return s;
   }

   /** What {@code v} is building, said ("Building an anvil by its workstation"); null if nothing. */
   static @Nullable String doing(Work w) {
      Block block = w.building == null ? null : block(w.building);
      if (block == null) {
         return null;
      }

      String what = new ItemStack(block).getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
      return "Building " + Products.article(what) + " " + what + " for its workshop";
   }
}

package com.wildminds.smithing;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * What tools' traits do as they mine (the rest is in ModularTool): a magnetic tool draws in what it breaks, a lustrous
 * one gets more experience out of ores; and a hammer breaks three by three.
 */
final class Traits {
   private record Pull(ServerLevel level, BlockPos at, ServerPlayer to, long when) {
   }

   private static final List<Pull> PULLS = new ArrayList<>();
   /** Breaking the blocks about a hammer's (so their breaking breaks no more). */
   private static final ThreadLocal<Boolean> SWEEPING = ThreadLocal.withInitial(() -> false);

   private Traits() {
   }

   static void mined(ServerLevel level, ServerPlayer p, ItemStack s, ToolData d, BlockState state, BlockPos pos) {
      if (d.has(Trait.MAGNETIC)) {
         PULLS.add(new Pull(level, pos, p, level.getGameTime()));
      }

      if (d.has(Trait.LUSTROUS) && ore(state) && p.getRandom().nextInt(2) == 0) {
         ExperienceOrb.award(level, net.minecraft.world.phys.Vec3.atCenterOf(pos), 1 + p.getRandom().nextInt(3));
      }

      if (s.getItem() instanceof ModularTool t && t.type == ToolType.HAMMER && !SWEEPING.get() && !p.isShiftKeyDown()) {
         sweep(level, p, s, state, pos);
      }
   }

   static boolean ore(BlockState s) {
      return s.is(BlockTags.GOLD_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.COPPER_ORES)
         || net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("_ore");
   }

   /** A hammer's blow: the eight blocks about {@code pos}, square to the way {@code p} looks (crouch to break one). */
   private static void sweep(ServerLevel level, ServerPlayer p, ItemStack s, BlockState state, BlockPos pos) {
      Direction look = Direction.orderedByNearest(p)[0];
      float hardness = state.getDestroySpeed(level, pos);
      SWEEPING.set(true);
      try {
         for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
               if (a == 0 && b == 0) {
                  continue;
               }

               BlockPos at = switch (look.getAxis()) {
                  case Y -> pos.offset(a, 0, b);
                  case X -> pos.offset(0, a, b);
                  case Z -> pos.offset(a, b, 0);
               };
               BlockState there = level.getBlockState(at);
               float h = there.getDestroySpeed(level, at);
               ToolData d = Tools.data(s);
               if (d == null || d.broken() || there.isAir() || h < 0.0F || h > hardness + 1.5F || !s.isCorrectToolForDrops(there)) {
                  continue;
               }

               p.gameMode.destroyBlock(at);
            }
         }
      } finally {
         SWEEPING.set(false);
      }
   }

   /** Each tick: what magnetic tools broke a moment ago, drawn to whoever broke it. */
   static void tick(MinecraftServer server) {
      if (PULLS.isEmpty()) {
         return;
      }

      for (Iterator<Pull> it = PULLS.iterator(); it.hasNext(); ) {
         Pull pull = it.next();
         long age = pull.level().getGameTime() - pull.when();
         if (age < 1L) {
            continue;
         }

         it.remove();
         if (!pull.to().isAlive() || pull.to().level() != pull.level()) {
            continue;
         }

         for (ItemEntity item : pull.level().getEntitiesOfClass(ItemEntity.class, new AABB(pull.at()).inflate(1.5), e -> e.getAge() < 10)) {
            item.setPos(pull.to().getX(), pull.to().getY() + 0.5, pull.to().getZ());
            item.setNoPickUpDelay();
         }
      }
   }
}

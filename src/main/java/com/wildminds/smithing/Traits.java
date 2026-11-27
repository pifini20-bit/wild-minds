package com.wildminds.smithing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * What tools' traits and kinds do as they are used (the rest is in ModularTool): a sledge hammer or excavator breaks the
 * blocks about the one it breaks, square to the face struck (crouch to break one); a broad axe fells the whole tree; a
 * cleaver may take its kill's head; a magnetic tool draws in what it breaks, a lustrous one gets more out of ores, a
 * tasty one feeds you a little, an insatiable one hits harder with every hit in a row.
 */
final class Traits {
   private record Pull(ServerLevel level, BlockPos at, ServerPlayer to, long when) {
   }

   private static final List<Pull> PULLS = new ArrayList<>();
   private static final List<Pull> SMELTS = new ArrayList<>();
   /** Breaking the blocks about a broad tool's (so their breaking breaks no more). */
   private static final ThreadLocal<Boolean> SWEEPING = ThreadLocal.withInitial(() -> false);
   /** The face each player last struck. */
   private static final Map<ServerPlayer, Direction> FACE = new WeakHashMap<>();
   /** Each attacker's hits in a row, and when the last was. */
   private static final Map<LivingEntity, long[]> STREAK = new WeakHashMap<>();

   private Traits() {
   }

   static void init() {
      net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
         if (player instanceof ServerPlayer p) {
            FACE.put(p, direction);
         }

         return net.minecraft.world.InteractionResult.PASS;
      });
      net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register(Traits::behead);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Traits::tick);
   }

   static void mined(ServerLevel level, ServerPlayer p, ItemStack s, ToolData d, BlockState state, BlockPos pos) {
      if (d.has(Trait.MAGNETIC)) {
         PULLS.add(new Pull(level, pos, p, level.getGameTime()));
      }

      if (d.has(Trait.AUTOSMELT)) {
         SMELTS.add(new Pull(level, pos, p, level.getGameTime()));
      }

      if (d.has(Trait.LUSTROUS) && ore(state) && p.getRandom().nextInt(2) == 0) {
         ExperienceOrb.award(level, net.minecraft.world.phys.Vec3.atCenterOf(pos), 1 + p.getRandom().nextInt(3));
      }

      if (d.has(Trait.TASTY) && p.getFoodData().needsFood() && p.getRandom().nextInt(10) == 0) {
         p.getFoodData().eat(1, 0.2F);
         level.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.4F,
            1.4F);
      }

      if (SWEEPING.get() || !(s.getItem() instanceof ModularTool t) || p.isShiftKeyDown()) {
         return;
      }

      boolean area = t.type.special == ToolType.Special.AREA || t.type == ToolType.SCYTHE;
      int radius = area ? 1 + d.modifier(Modifier.EXPANDED) : d.modifier(Modifier.EXPANDED);
      if (t.type.special == ToolType.Special.FELL && state.is(BlockTags.LOGS)) {
         fell(level, p, s, state, pos);
      } else if (t.type.special == ToolType.Special.VEIN && ore(state)) {
         vein(level, p, s, state, pos);
      } else if (radius > 0 && !t.type.weapon()) {
         sweep(level, p, s, state, pos, radius);
      }
   }

   static boolean ore(BlockState s) {
      return s.is(BlockTags.GOLD_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.COPPER_ORES)
         || net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("_ore");
   }

   /** The blocks about {@code pos} within {@code r}, square to the face struck (as hard as it or softer, and mined by it). */
   private static void sweep(ServerLevel level, ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, int r) {
      Direction face = FACE.getOrDefault(p, Direction.orderedByNearest(p)[0]);
      float hardness = state.getDestroySpeed(level, pos);
      SWEEPING.set(true);
      try {
         for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
               if (a == 0 && b == 0) {
                  continue;
               }

               BlockPos at = switch (face.getAxis()) {
                  case Y -> pos.offset(a, 0, b);
                  case X -> pos.offset(0, a, b);
                  case Z -> pos.offset(a, b, 0);
               };
               if (!breakable(level, s, at, hardness + 1.5F)) {
                  continue;
               }

               p.gameMode.destroyBlock(at);
            }
         }
      } finally {
         SWEEPING.set(false);
      }
   }

   private static boolean breakable(ServerLevel level, ItemStack s, BlockPos at, float hardest) {
      BlockState there = level.getBlockState(at);
      float h = there.getDestroySpeed(level, at);
      ToolData d = Tools.data(s);
      return d != null && !d.broken() && !there.isAir() && h >= 0.0F && h <= hardest && s.isCorrectToolForDrops(there);
   }

   /** A broad axe's blow at a log: every log of the tree joined to it, above it, comes down (up to a great tree's worth). */
   private static void fell(ServerLevel level, ServerPlayer p, ItemStack s, BlockState state, BlockPos pos) {
      Set<BlockPos> seen = new HashSet<>();
      ArrayDeque<BlockPos> next = new ArrayDeque<>();
      next.add(pos);
      seen.add(pos);
      List<BlockPos> logs = new ArrayList<>();
      while (!next.isEmpty() && logs.size() < 160) {
         BlockPos at = next.poll();
         for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
               for (int dz = -1; dz <= 1; dz++) {
                  BlockPos n = at.offset(dx, dy, dz);
                  if (n.getY() >= pos.getY() && seen.add(n) && level.getBlockState(n).is(BlockTags.LOGS)) {
                     logs.add(n);
                     next.add(n);
                  }
               }
            }
         }
      }

      SWEEPING.set(true);
      try {
         for (BlockPos at : logs) {
            ToolData d = Tools.data(s);
            if (d == null || d.broken()) {
               break;
            }

            p.gameMode.destroyBlock(at);
         }
      } finally {
         SWEEPING.set(false);
      }
   }

   /** A vein hammer's blow at an ore: the whole vein of it, joined to it, comes out (up to a big vein's worth). */
   private static void vein(ServerLevel level, ServerPlayer p, ItemStack s, BlockState state, BlockPos pos) {
      Set<BlockPos> seen = new HashSet<>();
      ArrayDeque<BlockPos> next = new ArrayDeque<>();
      next.add(pos);
      seen.add(pos);
      List<BlockPos> ore = new ArrayList<>();
      while (!next.isEmpty() && ore.size() < 48) {
         BlockPos at = next.poll();
         for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
            BlockPos k = n.immutable();
            if (seen.add(k) && level.getBlockState(k).is(state.getBlock())) {
               ore.add(k);
               next.add(k);
            }
         }
      }

      SWEEPING.set(true);
      try {
         for (BlockPos at : ore) {
            ToolData d = Tools.data(s);
            if (d == null || d.broken()) {
               break;
            }

            p.gameMode.destroyBlock(at);
         }
      } finally {
         SWEEPING.set(false);
      }
   }

   /** A cleaver's kill may lose its head (more often with luck). */
   private static void behead(LivingEntity dead, net.minecraft.world.damagesource.DamageSource source) {
      if (!(source.getEntity() instanceof ServerPlayer p) || !(dead.level() instanceof ServerLevel level)) {
         return;
      }

      ItemStack s = p.getMainHandItem();
      ToolData d = Tools.data(s);
      if (!(s.getItem() instanceof ModularTool t) || t.type.special != ToolType.Special.BEHEAD || d == null || d.broken()) {
         return;
      }

      Item head = head(dead);
      if (head != null && p.getRandom().nextInt(100) < 10 + 5 * d.modifier(Modifier.LUCK)) {
         ItemEntity drop = new ItemEntity(level, dead.getX(), dead.getY() + 0.5, dead.getZ(), new ItemStack(head));
         drop.setDefaultPickUpDelay();
         level.addFreshEntity(drop);
      }
   }

   private static @Nullable Item head(Entity e) {
      var type = e.getType();
      if (type == EntityTypes.ZOMBIE || type == EntityTypes.HUSK || type == EntityTypes.DROWNED) {
         return Items.ZOMBIE_HEAD;
      } else if (type == EntityTypes.SKELETON || type == EntityTypes.STRAY) {
         return Items.SKELETON_SKULL;
      } else if (type == EntityTypes.WITHER_SKELETON) {
         return Items.WITHER_SKELETON_SKULL;
      } else if (type == EntityTypes.CREEPER) {
         return Items.CREEPER_HEAD;
      } else if (type == EntityTypes.PIGLIN || type == EntityTypes.PIGLIN_BRUTE) {
         return Items.PIGLIN_HEAD;
      } else if (type == EntityTypes.PLAYER) {
         return Items.PLAYER_HEAD;
      }

      return null;
   }

   /** A hit by {@code by}: its streak goes on (if it was hitting just now) or begins. */
   static void hit(LivingEntity by, ToolData d) {
      if (!d.has(Trait.INSATIABLE)) {
         return;
      }

      long now = by.level().getGameTime();
      long[] st = STREAK.computeIfAbsent(by, k -> new long[2]);
      st[0] = now - st[1] <= 60L ? Math.min(6, st[0] + 1) : 1;
      st[1] = now;
   }

   /** {@code by}'s hits in a row, if it is hitting still. */
   static int streak(LivingEntity by) {
      long[] st = STREAK.get(by);
      return st == null || by.level().getGameTime() - st[1] > 60L ? 0 : (int)st[0];
   }

   /** Each tick: what autosmelting tools broke a moment ago, smelted; what magnetic tools broke, drawn to whoever broke it. */
   static void tick(MinecraftServer server) {
      for (Iterator<Pull> it = SMELTS.iterator(); it.hasNext(); ) {
         Pull pull = it.next();
         if (pull.level().getGameTime() - pull.when() < 1L) {
            continue;
         }

         it.remove();
         for (ItemEntity item : pull.level().getEntitiesOfClass(ItemEntity.class, new AABB(pull.at()).inflate(1.5), e -> e.getAge() < 10)) {
            ItemStack in = item.getItem();
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(in.copyWithCount(1));
            pull.level().recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, input, pull.level()).ifPresent(r -> {
               ItemStack out = r.value().assemble(input);
               if (!out.isEmpty()) {
                  item.setItem(out.copyWithCount(out.getCount() * in.getCount()));
                  pull.level().sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, item.getX(), item.getY() + 0.2, item.getZ(), 3, 0.1,
                     0.1, 0.1, 0.01);
               }
            });
         }
      }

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

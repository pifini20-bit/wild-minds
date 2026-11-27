package com.wildminds.smithing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A faucet, on a seared drain: used (or given a redstone pulse), it pours the smeltery's bottom metal into the casting
 * table or basin below it, until the cast is full or the metal runs out.
 */
public class Faucet extends SmithyEntity {
   static final int RATE = 6;
   boolean pouring;
   private boolean wasPowered;
   private int poured;
   /** The metal it shows pouring (a stream from its spout down into the cast), or null. */
   private Molten streaming;

   public Faucet(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return stack.isEmpty();
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      if (!stack.isEmpty()) {
         return false;
      }

      if (this.pouring) {
         this.pouring = false;
         return true;
      }

      String why = this.start(level);
      if (why != null) {
         tell(player, why);
      }

      return true;
   }

   @Override
   void powered(ServerLevel level, boolean on) {
      if (on && !this.wasPowered && !this.pouring) {
         this.start(level);
      }

      this.wasPowered = on;
   }

   /** Starts pouring; why not, if it cannot. */
   private String start(ServerLevel level) {
      Smeltery s = this.source(level);
      if (s == null) {
         return "smithing.wildminds.faucet.no_drain";
      }

      if (s.bottom() == null) {
         return "smithing.wildminds.faucet.empty";
      }

      if (!(level.getBlockEntity(this.worldPosition.below()) instanceof Casting c)) {
         return "smithing.wildminds.faucet.no_cast";
      }

      String no = c.wouldTake(s.bottom());
      if (no != null) {
         return no;
      }

      this.pouring = true;
      this.poured = 0;
      level.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.6F, 1.2F);
      return null;
   }

   /** Shows a stream of {@code m} falling from its spout (none, if null). */
   private void stream(ServerLevel level, Molten m) {
      this.streaming = m;
      Direction facing = this.getBlockState().getValue(SmithyBlock.FACING);
      boolean basin = level.getBlockEntity(this.worldPosition.below()) instanceof Casting c && c.basin();
      float cx = 0.5F + facing.getStepX() * 0.16F;
      float cz = 0.5F + facing.getStepZ() * 0.16F;
      float bottom = basin ? -0.75F : -0.02F;
      Shows.box(level, this.worldPosition, "stream", m == null ? null : Smithing.look(m), new org.joml.Vector3f(cx - 0.0625F, bottom, cz - 0.0625F),
         new org.joml.Vector3f(0.125F, 0.27F - bottom, 0.125F), 2.0);
   }

   private Smeltery source(ServerLevel level) {
      Direction facing = this.getBlockState().getValue(SmithyBlock.FACING);
      return level.getBlockEntity(this.worldPosition.relative(facing.getOpposite())) instanceof SearedDrain d ? d.smeltery(level) : null;
   }

   @Override
   void tick(ServerLevel level) {
      if (!this.pouring) {
         if (this.streaming != null) {
            this.stream(level, null);
         }

         return;
      }

      Smeltery s = this.source(level);
      Molten m = s == null ? null : s.bottom();
      if (m == null || !(level.getBlockEntity(this.worldPosition.below()) instanceof Casting c)) {
         this.pouring = false;
         return;
      }

      int room = c.room(m);
      if (room <= 0) {
         this.pouring = false;
         return;
      }

      int took = s.drain(m, Math.min(RATE, room));
      if (took <= 0) {
         this.pouring = false;
         return;
      }

      if (this.streaming != m) {
         this.stream(level, m);
      }

      c.pour(level, m, took);
      this.poured += took;
      // the stream of metal, falling into the cast
      for (int i = 0; i < 3; i++) {
         level.sendParticles(new DustParticleOptions(m.colour, 1.2F), this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.3 - i * 0.25,
            this.worldPosition.getZ() + 0.5, 2, 0.03, 0.05, 0.03, 0.0);
      }

      if (level.getGameTime() % 10L == 0L) {
         level.playSound(null, this.worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.4F, 1.4F);
      }
   }
}

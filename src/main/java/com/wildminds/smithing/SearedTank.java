package com.wildminds.smithing;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

/** A seared tank: holds up to four buckets of lava, a smeltery's fuel (pour it in, or take it out, by the bucket). */
public class SearedTank extends SmithyEntity {
   static final int MAX = 4000;
   int lava;

   public SearedTank(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.putInt("lava", this.lava);
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.lava = in.getIntOr("lava", 0);
   }

   void take(ServerLevel level, int mb) {
      this.lava = Math.max(0, this.lava - mb);
      this.level(level);
   }

   private void level(ServerLevel level) {
      this.setChanged();
      this.show(level);
      int fill = this.lava <= 0 ? 0 : Math.max(1, (int)Math.ceil(this.lava * 4.0 / MAX));
      BlockState s = this.getBlockState();
      if (s.getValue(SmithyBlock.LEVEL) != fill) {
         level.setBlock(this.worldPosition, s.setValue(SmithyBlock.LEVEL, fill), 3);
      }
   }

   @Override
   void show(ServerLevel level) {
      float full = Math.min(1.0F, this.lava / (float)MAX);
      Shows.box(level, this.worldPosition, "lava", full <= 0.0F ? null : Smithing.LAVA_LOOK.defaultBlockState(),
         new org.joml.Vector3f(0.13F, 0.13F, 0.13F), new org.joml.Vector3f(0.74F, 0.74F * full, 0.74F), 2.0);
   }

   @Override
   void tick(ServerLevel level) {
      // (what it shows, once it is in the world)
      if (level.getGameTime() % 200L == 11L) {
         this.show(level);
      }
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return stack.is(Items.LAVA_BUCKET) || stack.is(Items.BUCKET) || stack.isEmpty();
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      if (stack.is(Items.LAVA_BUCKET)) {
         if (this.lava + 1000 > MAX) {
            tell(player, "smithing.wildminds.tank.full");
            return true;
         }

         this.lava += 1000;
         if (!player.getAbilities().instabuild) {
            player.setItemInHand(hand, new ItemStack(Items.BUCKET));
         }

         level.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
         this.level(level);
         tell(player, "smithing.wildminds.tank.level", this.lava, MAX);
         return true;
      }

      if (stack.is(Items.BUCKET) && this.lava >= 1000) {
         this.lava -= 1000;
         consume(player, stack, 1);
         give(player, new ItemStack(Items.LAVA_BUCKET));
         level.playSound(null, this.worldPosition, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
         this.level(level);
         return true;
      }

      if (stack.isEmpty()) {
         tell(player, "smithing.wildminds.tank.level", this.lava, MAX);
         return true;
      }

      return false;
   }
}

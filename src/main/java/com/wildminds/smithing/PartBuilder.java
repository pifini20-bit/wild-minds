package com.wildminds.smithing;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A part builder: shapes wood, stone, flint and bone into tool parts. Use it with an empty hand to choose the part (its
 * pattern shows on top; crouch to go back), then with the material: so many planks, cobblestone, flint or bone make it.
 * Metal parts are cast, or forged by hand.
 */
public class PartBuilder extends SmithyEntity {
   int shape;

   public PartBuilder(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   Part part() {
      return Part.values()[Math.floorMod(this.shape, Part.values().length)];
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.putInt("shape", this.shape);
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.shape = in.getIntOr("shape", 0);
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return stack.isEmpty() || Material.shaped(stack) != null;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      Part p = this.part();
      if (stack.isEmpty()) {
         this.shape = Math.floorMod(this.shape + (player.isShiftKeyDown() ? -1 : 1), Part.values().length);
         p = this.part();
         level.playSound(null, this.worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.7F, 1.0F);
         tell(player, Component.translatable("smithing.wildminds.builder.pattern", Component.translatable("item.wildminds." + p.id), p.cost)
            .withStyle(ChatFormatting.GRAY));
         this.changed();
         return true;
      }

      Material m = Material.shaped(stack);
      if (m == null) {
         if (Material.repairing(stack) != null) {
            tell(player, "smithing.wildminds.builder.metal");
            return true;
         }

         return false;
      }

      if (stack.getCount() < p.cost && !player.getAbilities().instabuild) {
         tell(player, "smithing.wildminds.builder.needs", p.cost, stack.getHoverName());
         return true;
      }

      consume(player, stack, p.cost);
      ItemStack made = PartItem.of(p, m);
      made.set(Smithing.GRADE, new Grade(50, 50, true, player.getName().getString()));
      give(player, made);
      level.playSound(null, this.worldPosition, m == Material.WOOD ? SoundEvents.AXE_STRIP : SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.8F, 1.0F);
      return true;
   }

   @Override
   void show(ServerLevel level) {
      Shows.flat(level, this.worldPosition, "pattern", new ItemStack(Smithing.part(this.part())), 0.0F, 1.01F, 0.0F, 0.55F, 0.4F);
   }

   @Override
   void tick(ServerLevel level) {
      // (what it shows, once it is in the world)
      if (level.getGameTime() % 200L == 7L) {
         this.show(level);
      }
   }
}

package com.wildminds.smithing;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A part builder: opened, it shapes wood, stone, flint and bone into tool parts (PartBuilderMenu). What is left in it
 * stays there, lying on its top.
 */
public class PartBuilder extends SmithyEntity {
   final SimpleContainer items = new SimpleContainer(2) {
      @Override
      public void setChanged() {
         super.setChanged();
         PartBuilder.this.changed();
      }
   };

   public PartBuilder(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.store("pattern", ItemStack.OPTIONAL_CODEC, this.items.getItem(0));
      out.store("material", ItemStack.OPTIONAL_CODEC, this.items.getItem(1));
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.items.setItem(0, in.read("pattern", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
      this.items.setItem(1, in.read("material", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return true;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      player.openMenu(new SimpleMenuProvider((id, inv, p) -> new PartBuilderMenu(id, inv, this.items, ContainerLevelAccess.create(level,
         this.worldPosition)), Component.translatable("block.wildminds.part_builder")));
      return true;
   }

   @Override
   void show(ServerLevel level) {
      Shows.flat(level, this.worldPosition, "pattern", this.items.getItem(0), -0.2F, 1.01F, 0.0F, 0.45F, 0.3F);
      Shows.flat(level, this.worldPosition, "material", this.items.getItem(1), 0.22F, 1.015F, 0.1F, 0.45F, -0.4F);
   }

   @Override
   void removed(ServerLevel level) {
      Containers.dropContents(level, this.worldPosition, this.items);
   }
}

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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A tool station or a tool forge: opened, it puts parts together into tools, and adds modifiers to tools and mends them
 * (ToolStationMenu). What is left in it stays there, laid out on its top.
 */
public class ToolStation extends SmithyEntity {
   final SimpleContainer items = new SimpleContainer(ToolStationMenu.INPUTS) {
      @Override
      public void setChanged() {
         super.setChanged();
         ToolStation.this.changed();
      }
   };

   public ToolStation(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   boolean forge() {
      return this.kind() == Smithy.TOOL_FORGE;
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      for (int i = 0; i < ToolStationMenu.INPUTS; i++) {
         out.store("slot" + i, ItemStack.OPTIONAL_CODEC, this.items.getItem(i));
      }
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      for (int i = 0; i < ToolStationMenu.INPUTS; i++) {
         this.items.setItem(i, in.read("slot" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
      }
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return true;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      boolean forge = this.forge();
      player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ToolStationMenu(id, inv, this.items, ContainerLevelAccess.create(level,
         this.worldPosition), forge), Component.translatable(forge ? "block.wildminds.tool_forge" : "block.wildminds.tool_station")));
      return true;
   }

   @Override
   void show(ServerLevel level) {
      // laid out on its top as they lie in its slots
      for (int i = 0; i < ToolStationMenu.INPUTS; i++) {
         int[] at = ToolStationMenu.AT[i];
         float dx = (at[0] - 44) / 72.0F;
         float dz = (at[1] - 35) / 72.0F;
         Shows.item(level, this.worldPosition, "part" + i, this.items.getItem(i), new Vector3f(dx, 1.01F + i * 0.002F, dz), 0.4F,
            new Quaternionf().rotateX((float)(-Math.PI / 2)).rotateZ(0.6F));
      }
   }

   @Override
   void removed(ServerLevel level) {
      Containers.dropContents(level, this.worldPosition, this.items);
   }
}

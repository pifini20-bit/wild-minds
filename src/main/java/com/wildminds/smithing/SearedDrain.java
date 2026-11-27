package com.wildminds.smithing;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A seared drain, in a smeltery's wall: the way its metal out (a faucet against it pours it). */
public class SearedDrain extends SmithyEntity {
   /** Its smeltery's controller (set as the smeltery looks at its walls). */
   @Nullable BlockPos controller;

   public SearedDrain(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   @Nullable Smeltery smeltery(ServerLevel level) {
      if (this.controller != null && level.getBlockEntity(this.controller) instanceof Smeltery s && s.formed) {
         return s;
      }

      // (not yet known: any controller near whose walls take it in)
      for (BlockPos p : BlockPos.betweenClosed(this.worldPosition.offset(-8, -8, -8), this.worldPosition.offset(8, 1, 8))) {
         if (level.getBlockEntity(p) instanceof Smeltery s) {
            s.check(level);
            if (this.controller != null && this.controller.equals(p.immutable())) {
               return s;
            }
         }
      }

      return null;
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return false;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      return false;
   }
}

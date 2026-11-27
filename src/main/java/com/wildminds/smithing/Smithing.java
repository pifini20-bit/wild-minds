package com.wildminds.smithing;

import net.minecraft.world.level.block.state.BlockState;

public final class Smithing {
   private Smithing() {
   }

   /** Whether {@code s} is a smeltery's heat (a villager smith heats its iron there as at a furnace). */
   public static boolean heat(BlockState s) {
      return false;
   }
}

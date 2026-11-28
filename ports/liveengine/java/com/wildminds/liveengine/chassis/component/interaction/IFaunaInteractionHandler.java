package com.wildminds.liveengine.chassis.component.interaction;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.wildminds.liveengine.chassis.FaunaBase;

public interface IFaunaInteractionHandler {
   InteractionResult handle(FaunaBase var1, Player var2, InteractionHand var3);

   default boolean claims(FaunaBase body, Player player, ItemStack stack) {
      return false;
   }
}

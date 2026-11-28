package com.wildminds.liveengine.chassis.component.interaction;

import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import com.wildminds.liveengine.chassis.FaunaBase;

public class LootInteractionHandler implements IFaunaInteractionHandler {
   @Override
   public InteractionResult handle(FaunaBase body, Player player, InteractionHand hand) {
      UUID robbed = body.loot();
      if (robbed != null && robbed.equals(player.getUUID())) {
         if (!body.level().isClientSide()) {
            body.dropLoot();
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.PASS;
      }
   }
}

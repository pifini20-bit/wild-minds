package com.wildminds.liveengine.mixin.fabric;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.wildminds.liveengine.platform.event.CommonEvents;

/** CommonEvents.BLOCK_PLACED (Forge: BlockEvent.EntityPlaceEvent) for blocks placed from an item, on the server. */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
   @Inject(method = "place", at = @At("RETURN"))
   private void liveengine$placed(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
      if (!context.getLevel().isClientSide() && cir.getReturnValue().consumesAction()) {
         for (CommonEvents.BlockChange l : CommonEvents.BLOCK_PLACED.all()) {
            l.onBlock(context.getLevel(), context.getClickedPos());
         }
      }
   }
}

package pifini20bit.dominanceambitionbookofdragons.entity.component.interaction;

import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.interaction.IFaunaInteractionHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pifini20bit.dominanceambitionbookofdragons.entity.component.ShearingComponent;

public class ShearingInteractionHandler implements IFaunaInteractionHandler {
   public InteractionResult handle(FaunaBase dragon, Player player, InteractionHand hand) {
      ItemStack itemstack = player.getItemInHand(hand);
      boolean isOwner = dragon.getOwnerUUID() != null && player.getUUID().equals(dragon.getOwnerUUID());
      if (itemstack.is(Items.SHEARS) && dragon.isTame() && isOwner) {
         ShearingComponent shearingComponent = (ShearingComponent)dragon.componentRegistry.get(ShearingComponent.class);
         if (shearingComponent.getShearingCooldownTicks() > 0) {
            return InteractionResult.FAIL;
         } else {
            shearingComponent.shearForScales(player, hand);
            return InteractionResult.SUCCESS;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean claims(FaunaBase dragon, Player player, ItemStack stack) {
      return stack.is(Items.SHEARS);
   }
}

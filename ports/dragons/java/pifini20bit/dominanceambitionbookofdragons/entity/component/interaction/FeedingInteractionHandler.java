package pifini20bit.dominanceambitionbookofdragons.entity.component.interaction;

import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.interaction.IFaunaInteractionHandler;
import com.wildminds.liveengine.fauna.api.Delivery;
import com.wildminds.liveengine.fauna.api.Kindness;
import com.wildminds.liveengine.fauna.core.FaunaMind;
import com.wildminds.liveengine.fauna.know.Courtship.Act;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.sound.RefusalTelegraph;

public class FeedingInteractionHandler implements IFaunaInteractionHandler {
   public InteractionResult handle(FaunaBase dragon, Player player, InteractionHand hand) {
      ItemStack itemstack = player.getItemInHand(hand);
      if (dragon instanceof DragonBase picky && picky.isDislikedFood(itemstack)) {
         picky.refuse(player, itemstack);
         return InteractionResult.sidedSuccess(dragon.level().isClientSide());
      } else if (!dragon.isFood(itemstack)) {
         return InteractionResult.PASS;
      } else if ((!dragon.isTame() || dragon.isEstranged()) && !beggingAt(dragon, player)) {
         RefusalTelegraph.emit(dragon);
         FaunaMind courted = dragon.faunaMind();
         if (courted != null && courted.knowledge().courtship().sated(player.getUUID(), Act.MEAL)) {
            dragon.tellSated(player.getUUID());
         }

         return InteractionResult.FAIL;
      } else {
         dragon.awardGift(player, itemstack, Delivery.HAND);
         float craving = dragon.cravingFor(itemstack);
         float relish = dragon.relishFor(itemstack);
         dragon.getNeedsSystem().eat(itemstack);
         FaunaMind mind = dragon.faunaMind();
         if (mind != null && !dragon.level().isClientSide()) {
            mind.perception()
               .deliver(dragon, new Kindness(player.getUUID(), dragon.kindOfAttacker(player), player.position(), mind.age(), Delivery.HAND, craving, relish));
         }

         if (!player.getAbilities().instabuild) {
            itemstack.shrink(1);
         }

         dragon.level().broadcastEntityEvent(dragon, (byte)7);
         return InteractionResult.SUCCESS;
      }
   }

   private static boolean beggingAt(FaunaBase dragon, Player player) {
      FaunaMind mind = dragon.faunaMind();
      return mind != null && mind.beggingAt(player.getUUID());
   }

   public boolean claims(FaunaBase dragon, Player player, ItemStack stack) {
      return dragon.isFood(stack) || dragon instanceof DragonBase picky && picky.isDislikedFood(stack);
   }
}

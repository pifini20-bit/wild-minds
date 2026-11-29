package pifini20bit.dominanceambitionbookofdragons.entity.component.interaction;

import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.interaction.IFaunaInteractionHandler;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pifini20bit.dominanceambitionbookofdragons.entity.component.InventoryComponent;

public class SaddleInteractionHandler implements IFaunaInteractionHandler {
   public static final int CHEST_LEVEL = 5;

   public InteractionResult handle(FaunaBase dragon, Player player, InteractionHand hand) {
      if (dragon.refusesTack()) {
         return InteractionResult.PASS;
      } else {
         InventoryComponent inventory = (InventoryComponent)dragon.componentRegistry.get(InventoryComponent.class);
         if (inventory == null) {
            return InteractionResult.PASS;
         } else {
            ItemStack itemstack = player.getItemInHand(hand);
            boolean isOwner = dragon.getOwnerUUID() != null && player.getUUID().equals(dragon.getOwnerUUID());
            if (itemstack.is(Items.SADDLE) && !inventory.isSaddled() && dragon.isTame() && isOwner) {
               inventory.getInventory().setItem(0, itemstack.split(1));
               inventory.updateEquipment();
               dragon.playSound(SoundEvents.HORSE_SADDLE.value(), 1.0F, 1.0F);
               return InteractionResult.SUCCESS;
            } else if (itemstack.is(Items.CHEST) && !inventory.hasChest() && dragon.isTame() && isOwner && dragon.bondLevel(player.getUUID()) >= 5
               )
             {
               inventory.getInventory().setItem(1, itemstack.split(1));
               inventory.updateEquipment();
               dragon.playSound(SoundEvents.DONKEY_CHEST, 1.0F, 1.0F);
               return InteractionResult.SUCCESS;
            } else {
               return InteractionResult.PASS;
            }
         }
      }
   }

   public boolean claims(FaunaBase dragon, Player player, ItemStack stack) {
      return stack.is(Items.SADDLE) || stack.is(Items.CHEST);
   }
}

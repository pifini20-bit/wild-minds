package pifini20bit.dominanceambitionbookofdragons.item.custom;

import java.util.UUID;
import com.wildminds.liveengine.chassis.component.CommandComponent;
import com.wildminds.liveengine.chassis.component.command.Modifier;
import com.wildminds.liveengine.chassis.component.command.Stance;
import com.wildminds.liveengine.fauna.core.FaunaMind;
import com.wildminds.liveengine.fauna.know.Courtship;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item.Properties;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.component.InventoryComponent;

public class DragonDebugTameStick extends Item {
   private static final int PERMISSION_LEVEL = 2;

   public DragonDebugTameStick(Properties properties) {
      super(properties);
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      if (!player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) {
         return InteractionResult.PASS;
      } else if (player.level().isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (!(target instanceof DragonBase dragon)) {
         return InteractionResult.PASS;
      } else if (dragon.isTame()) {
         String owner = dragon.getOwner() != null ? dragon.getOwner().getName().getString() : "owner offline";
         player.sendOverlayMessage(Component.literal("§6[DEBUG] Already tamed by: §f" + owner));
         return InteractionResult.SUCCESS;
      } else {
         UUID id = player.getUUID();
         FaunaMind mind = dragon.faunaMind();
         if (mind != null) {
            mind.knowledge().social().stage(id, 1.0F);
         }

         boolean throughTheLadder = mind != null && mind.forceStage(id, Courtship.length(dragon.rideable()));
         if (!throughTheLadder) {
            dragon.adopt(id);
         }

         dragon.setBond(id, 1000);
         InventoryComponent inventory = (InventoryComponent)dragon.componentRegistry.get(InventoryComponent.class);
         if (inventory != null && dragon.getInventory().getItem(0).isEmpty()) {
            dragon.getInventory().setItem(0, new ItemStack(Items.SADDLE));
            inventory.updateEquipment();
         }

         ((CommandComponent)dragon.componentRegistry.get(CommandComponent.class)).setCommandForced(Stance.STAY, Modifier.REST);
         player.displayClientMessage(
            Component.literal(
               "§a[DEBUG] Tamed + saddled + bonded, STAY: §f" + dragon.getName().getString() + (throughTheLadder ? "" : " §7(direct: it had not seen you yet)")
            ),
            true
         );
         dragon.level().broadcastEntityEvent(dragon, (byte)7);
         return InteractionResult.SUCCESS;
      }
   }
}

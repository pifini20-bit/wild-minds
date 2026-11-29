package pifini20bit.dominanceambitionbookofdragons.item.custom;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import pifini20bit.dominanceambitionbookofdragons.client.util.BookOfDragonsClientHelper;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;

public class BookOfDragonsItem extends Item {
   public BookOfDragonsItem(Properties properties) {
      super(properties);
   }

   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack itemStack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         BookOfDragonsClientHelper.openBookScreen(null);
      }

      return InteractionResult.SUCCESS;
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
      if (entity instanceof DragonBase dragon && dragon.isTame() && player.getUUID().equals(dragon.getOwnerUUID())) {
         if (player.isShiftKeyDown()) {
            if (!entity.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
               dragon.openGui(serverPlayer);
            }
         } else if (entity.level().isClientSide()) {
            BookOfDragonsClientHelper.openBookScreen(dragon.getUUID());
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.PASS;
      }
   }

   public void appendHoverText(ItemStack pStack, net.minecraft.world.item.Item.TooltipContext pLevel, net.minecraft.world.item.component.TooltipDisplay display$, java.util.function.Consumer<Component> adder$, TooltipFlag pIsAdvanced) {
      List<Component> pTooltipComponents = new java.util.ArrayList<>();
      try {
         this.appendHoverText$(pStack, pTooltipComponents, pIsAdvanced);
      } finally {
         pTooltipComponents.forEach(adder$);
      }
   }

   private void appendHoverText$(ItemStack pStack, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
      pTooltipComponents.add(Component.translatable("item.dominanceambitionbookofdragons.book_of_dragons.tooltip"));
      pTooltipComponents.add(Component.translatable("item.dominanceambitionbookofdragons.book_of_dragons.tooltip.shift_use"));
   }
}

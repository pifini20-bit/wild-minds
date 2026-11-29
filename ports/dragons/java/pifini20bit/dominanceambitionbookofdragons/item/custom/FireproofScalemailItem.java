package pifini20bit.dominanceambitionbookofdragons.item.custom;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class FireproofScalemailItem extends Item {
   public FireproofScalemailItem(Properties properties) {
      super(properties);
   }

   public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, net.minecraft.world.item.component.TooltipDisplay display$, java.util.function.Consumer<Component> adder$, TooltipFlag isAdvanced) {
      List<Component> tooltipComponents = new java.util.ArrayList<>();
      try {
         this.appendHoverText$(stack, tooltipComponents, isAdvanced);
      } finally {
         tooltipComponents.forEach(adder$);
      }
   }

   private void appendHoverText$(ItemStack stack, List<Component> tooltipComponents, TooltipFlag isAdvanced) {
      tooltipComponents.add(Component.translatable("item.dominanceambitionbookofdragons.fireproof_scalemail.description").withStyle(ChatFormatting.GOLD));
      tooltipComponents.add(Component.translatable("item.dominanceambitionbookofdragons.fireproof_scalemail.properties").withStyle(ChatFormatting.GRAY));
      tooltipComponents.add(Component.translatable("item.dominanceambitionbookofdragons.fireproof_scalemail.crafting_hint").withStyle(ChatFormatting.BLUE));
   }

   public boolean isFireResistant() {
      return true;
   }
}

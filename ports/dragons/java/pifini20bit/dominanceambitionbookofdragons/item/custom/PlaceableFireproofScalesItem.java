package pifini20bit.dominanceambitionbookofdragons.item.custom;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class PlaceableFireproofScalesItem extends BlockItem {
   private final DragonType dragonType;
   private final int color;

   public PlaceableFireproofScalesItem(Block block, Properties properties, DragonType dragonType, int color) {
      super(block, properties);
      this.dragonType = dragonType;
      this.color = color;
   }

   public DragonType getDragonType() {
      return this.dragonType;
   }

   public int getColor() {
      return this.color;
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
      tooltipComponents.add(
         Component.translatable("item.dominanceambitionbookofdragons.fireproof_scales.dragon_type", new Object[]{this.dragonType.getEntityType().getDescription()})
            .withStyle(ChatFormatting.GRAY)
      );
      tooltipComponents.add(Component.translatable("item.dominanceambitionbookofdragons.fireproof_scales.description").withStyle(ChatFormatting.GOLD));
      tooltipComponents.add(Component.translatable("item.dominanceambitionbookofdragons.fireproof_scales.crafting_hint").withStyle(ChatFormatting.BLUE));
      tooltipComponents.add(Component.translatable("item.dominanceambitionbookofdragons.placeable_scales.placement_hint").withStyle(ChatFormatting.GREEN));
   }

   public boolean isFireResistant() {
      return true;
   }
}

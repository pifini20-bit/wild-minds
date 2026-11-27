package com.wildminds.smithing;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A smithing hammer, for shaping hot metal on an anvil (each blow wears it). Its tier is the hardest metal it can work:
 * a stone hammer copper, gold and rose gold; an iron one iron, amethyst bronze and slimesteel too; a steel one steel and
 * netherite. Crouch and use it on stone to cut a stone anvil, or on an anvil to make it a smithing anvil.
 */
public class SmithingHammer extends Item {
   public final int tier;

   public SmithingHammer(int tier, Properties properties) {
      super(properties);
      this.tier = tier;
   }

   @Override
   public void appendHoverText(ItemStack s, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
      out.accept(Component.translatable("smithing.wildminds.hammer.tier" + this.tier).withStyle(ChatFormatting.GRAY));
      out.accept(Component.translatable("smithing.wildminds.hammer.anvil").withStyle(ChatFormatting.DARK_GRAY));
   }
}

package pifini20bit.dominanceambitionbookofdragons.compat.v20;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

public final class TradesImpl {
   private TradesImpl() {
   }

   public static MerchantOffer offer(ItemStack price, ItemStack result, int maxUses, int xp, float priceMultiplier) {
      return new MerchantOffer(cost(price), result, maxUses, xp, priceMultiplier);
   }

   public static MerchantOffer offer(ItemStack price, ItemStack price2, ItemStack result, int maxUses, int xp, float priceMultiplier) {
      return new MerchantOffer(cost(price), java.util.Optional.of(cost(price2)), result, maxUses, xp, priceMultiplier);
   }

   private static net.minecraft.world.item.trading.ItemCost cost(ItemStack stack) {
      return new net.minecraft.world.item.trading.ItemCost(stack.getItem(), stack.getCount());
   }
}

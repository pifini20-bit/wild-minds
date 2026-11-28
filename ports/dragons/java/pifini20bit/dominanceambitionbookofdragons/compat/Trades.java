package pifini20bit.dominanceambitionbookofdragons.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import pifini20bit.dominanceambitionbookofdragons.compat.v20.TradesImpl;

public final class Trades {
   private Trades() {
   }

   public static MerchantOffer offer(ItemStack price, ItemStack result, int maxUses, int xp, float priceMultiplier) {
      return TradesImpl.offer(price, result, maxUses, xp, priceMultiplier);
   }

   public static MerchantOffer offer(ItemStack price, ItemStack price2, ItemStack result, int maxUses, int xp, float priceMultiplier) {
      return TradesImpl.offer(price, price2, result, maxUses, xp, priceMultiplier);
   }
}

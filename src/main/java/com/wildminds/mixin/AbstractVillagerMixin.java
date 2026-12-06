package com.wildminds.mixin;

import com.wildminds.villager.People;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A trade made with a villager: they remember it, warm to whoever traded, and thank them (People.traded). And a trade
 * with nothing in it (goods that could not be made, as a stack too big for its kind) is dropped: it cannot be shown to
 * a player (their game would be thrown out of the world), so it is never kept, nor sent.
 */
@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerMixin {
   @Inject(method = "getOffers", at = @At("RETURN"))
   private void wildminds$noEmptyTrades(CallbackInfoReturnable<MerchantOffers> cir) {
      MerchantOffers made = cir.getReturnValue();
      if (made != null) {
         made.removeIf(o -> o.getResult().isEmpty() || o.getCostA().isEmpty());
      }
   }

   @Inject(method = "notifyTrade", at = @At("TAIL"))
   private void wildminds$traded(MerchantOffer offer, CallbackInfo ci) {
      if ((Object)this instanceof com.wildminds.folk.WildFolk v) {
         People.traded(v);
      }
   }
}

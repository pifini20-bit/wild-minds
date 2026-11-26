package com.wildminds.mixin;

import com.wildminds.villager.People;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A trade made with a villager: they remember it, warm to whoever traded, and thank them (People.traded). */
@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerMixin {
   @Inject(method = "notifyTrade", at = @At("TAIL"))
   private void wildminds$traded(MerchantOffer offer, CallbackInfo ci) {
      if ((Object)this instanceof Villager v) {
         People.traded(v);
      }
   }
}

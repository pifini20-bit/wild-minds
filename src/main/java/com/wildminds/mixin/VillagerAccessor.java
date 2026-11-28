package com.wildminds.mixin;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * A villager's own trading, for the workshop: opening its classic trades for a player (as a right click would), and the
 * experience a trade gives it (so orders placed at its workshop count towards its next level, as trades do), and its rising
 * a level the game's own way (for what it learns by its own work).
 */
@Mixin(Villager.class)
public interface VillagerAccessor {
   @Invoker("startTrading")
   void wildminds$startTrading(Player player);

   @Invoker("rewardTradeXp")
   void wildminds$rewardTradeXp(MerchantOffer offer);

   /** Up a level in its trade, with the new level's trades (as trading enough would). */
   @Invoker("increaseMerchantCareer")
   void wildminds$increaseMerchantCareer(net.minecraft.server.level.ServerLevel level);

   /** Whether it is to rise a level in a moment (the game's own rise, after a trade: its new trades, and it glows). */
   @Accessor("increaseProfessionLevelOnUpdate")
   boolean wildminds$getRising();

   @Accessor("increaseProfessionLevelOnUpdate")
   void wildminds$setRising(boolean rising);

   /** The moment till then (ticks). */
   @Accessor("updateMerchantTimer")
   void wildminds$setMerchantTimer(int ticks);
}

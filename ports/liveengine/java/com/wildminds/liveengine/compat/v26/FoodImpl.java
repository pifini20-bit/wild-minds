package com.wildminds.liveengine.compat.v26;

import javax.annotation.Nullable;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

public final class FoodImpl {
   private FoodImpl() {
   }

   @Nullable
   public static FoodProperties of(Item item) {
      return item.components().get(net.minecraft.core.component.DataComponents.FOOD);
   }

   public static int nutrition(FoodProperties food) {
      return food.nutrition();
   }

   public static float saturation(FoodProperties food) {
      return food.saturation();
   }
}

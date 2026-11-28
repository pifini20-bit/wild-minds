package com.wildminds.liveengine.compat;

import javax.annotation.Nullable;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import com.wildminds.liveengine.compat.v20.FoodImpl;

public final class Food {
   private Food() {
   }

   @Nullable
   public static FoodProperties of(Item item) {
      return FoodImpl.of(item);
   }

   public static int nutrition(FoodProperties food) {
      return FoodImpl.nutrition(food);
   }

   public static float saturation(FoodProperties food) {
      return FoodImpl.saturation(food);
   }
}

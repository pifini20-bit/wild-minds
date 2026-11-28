package com.wildminds.liveengine.progression;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class LockedRecipes {
   private static final List<Predicate<Identifier>> LOCKS = new CopyOnWriteArrayList<>();

   private LockedRecipes() {
   }

   public static void lock(Predicate<Identifier> which) {
      LOCKS.add(which);
   }

   public static boolean locked(Identifier recipe) {
      for (Predicate<Identifier> lock : LOCKS) {
         if (lock.test(recipe)) {
            return true;
         }
      }

      return false;
   }

   public static boolean mayCraft(ServerPlayer player, Identifier recipe) {
      return !locked(recipe) || player.getRecipeBook().contains(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, recipe));
   }
}

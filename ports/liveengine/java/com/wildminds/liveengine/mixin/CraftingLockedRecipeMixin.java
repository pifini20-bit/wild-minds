package com.wildminds.liveengine.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.wildminds.liveengine.progression.LockedRecipes;

@Mixin({CraftingMenu.class})
public abstract class CraftingLockedRecipeMixin {
   @Redirect(
      method = {"slotChangedCraftingGrid"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/inventory/ResultContainer;setRecipeUsed(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/crafting/RecipeHolder;)Z"
      )
   )
   private static boolean liberanimalium$lockedRecipe(ResultContainer result, ServerPlayer player, net.minecraft.world.item.crafting.RecipeHolder<?> recipe) {
      return LockedRecipes.mayCraft(player, recipe.id().identifier()) && result.setRecipeUsed(player, recipe);
   }
}

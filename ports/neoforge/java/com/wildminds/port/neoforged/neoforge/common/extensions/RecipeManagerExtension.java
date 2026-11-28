package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;

/** NeoForge's RecipeManager#recipeMap (injected into RecipeManager). */
public interface RecipeManagerExtension {
    default RecipeMap recipeMap() {
        return ((RecipeManager) this).recipes;
    }
}

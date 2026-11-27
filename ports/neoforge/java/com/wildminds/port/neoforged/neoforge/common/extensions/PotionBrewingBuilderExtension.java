package com.wildminds.port.neoforged.neoforge.common.extensions;

import com.wildminds.port.neoforged.neoforge.common.brewing.IBrewingRecipe;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * NeoForge's PotionBrewing.Builder#addRecipe (injected into the builder): item to item brewing recipes beyond vanilla's
 * potion mixes. They are collected here; applying them needs NeoForge's PotionBrewing patch (to do: a PotionBrewing mixin
 * consulting {@link #RECIPES}).
 */
public interface PotionBrewingBuilderExtension {
    List<IBrewingRecipe> RECIPES = new CopyOnWriteArrayList<>();

    default void addRecipe(IBrewingRecipe recipe) {
        RECIPES.add(recipe);
    }
}

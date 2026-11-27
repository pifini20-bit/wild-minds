package com.wildminds.port.neoforged.compat;

import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.minecraft.world.item.crafting.Ingredient;

/** NeoForge's {@code com.wildminds.port.neoforged.compat.Ingredients.of(ICustomIngredient)} (a patched constructor): Fabric's custom ingredient wrapper. */
public final class Ingredients {
    public static Ingredient of(CustomIngredient custom) {
        return custom.toVanilla();
    }

    private Ingredients() {}
}

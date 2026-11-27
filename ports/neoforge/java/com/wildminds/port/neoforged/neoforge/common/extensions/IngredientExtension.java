package com.wildminds.port.neoforged.neoforge.common.extensions;

import com.wildminds.port.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

/**
 * What NeoForge's patch adds to Ingredient (injected into it). Custom ingredients are Fabric's here (NeoForge's
 * {@link ICustomIngredient} extends Fabric's), so these read Fabric's custom ingredient.
 */
public interface IngredientExtension {
    private Ingredient self() {
        return (Ingredient) this;
    }

    /** A vanilla ingredient: a set of items, no stack tests. */
    default boolean isSimple() {
        return !self().requiresTesting();
    }

    default boolean isCustom() {
        return self().getCustomIngredient() != null;
    }

    /** The NeoForge custom ingredient behind this, if it is one. */
    @Nullable
    default ICustomIngredient getNeoCustomIngredient() {
        return self().getCustomIngredient() instanceof ICustomIngredient custom ? custom : null;
    }

    /** The item set of a vanilla ingredient. */
    default HolderSet<Item> getValues() {
        return self().values;
    }
}

package com.wildminds.test.tconstruct;

import net.minecraft.world.item.ItemStack;

/** The client test's JEI step, apart from {@code TinkersChecks} so that class loads without JEI installed. */
public final class TinkersJeiChecks {
    /** For the client test (with JEI): shows JEI's recipes that use {@code stack} as their station; false without JEI's runtime. */
    public static boolean showJeiRecipes(ItemStack stack) {
        var runtime = slimeknights.tconstruct.plugin.jei.TConstructJEIPlugin.runtime;
        if (runtime == null) return false;
        var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.CRAFTING_STATION,
                mezz.jei.api.constants.VanillaTypes.ITEM_STACK, stack);
        runtime.getRecipesGui().show(focus);
        return true;
    }

    private TinkersJeiChecks() {}
}

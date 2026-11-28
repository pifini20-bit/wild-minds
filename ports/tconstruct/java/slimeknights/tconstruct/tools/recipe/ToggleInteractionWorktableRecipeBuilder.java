package slimeknights.tconstruct.tools.recipe;

import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.tconstruct.library.recipe.worktable.AbstractSizedIngredientRecipeBuilder;
import slimeknights.tconstruct.library.recipe.worktable.AbstractWorktableRecipe;

/**
 * Builder for {@link ToggleInteractionWorktableRecipe}
 */
public class ToggleInteractionWorktableRecipeBuilder extends AbstractSizedIngredientRecipeBuilder<ToggleInteractionWorktableRecipeBuilder> {
  private Ingredient tools = AbstractWorktableRecipe.DEFAULT_TOOLS;

  @Override
  public void save(RecipeOutput consumer) {
    save(consumer, tools.items().findFirst().map(holder -> Loadables.ITEM.getKey(holder.value())).orElseThrow());
  }

  @Override
  public void save(RecipeOutput consumer, Identifier id) {
    if (inputs.isEmpty()) {
      throw new IllegalStateException("Must have at least one ingredient");
    }
    var key = recipeKey(id);
    consumer.accept(key, new ToggleInteractionWorktableRecipe(id, tools, inputs), buildOptionalAdvancement(key, "modifiers"));
  }

  /**
   * @return {@code this}.
   */
  public ToggleInteractionWorktableRecipeBuilder tools(final Ingredient tools) {
    this.tools = tools;
    return this;
  }

  private ToggleInteractionWorktableRecipeBuilder() {
  }

  public static ToggleInteractionWorktableRecipeBuilder builder() {
    return new ToggleInteractionWorktableRecipeBuilder();
  }
}

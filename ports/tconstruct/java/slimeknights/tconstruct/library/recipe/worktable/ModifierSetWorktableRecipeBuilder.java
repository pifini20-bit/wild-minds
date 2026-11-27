package slimeknights.tconstruct.library.recipe.worktable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.tconstruct.library.json.predicate.modifier.ModifierPredicate;
import slimeknights.tconstruct.library.modifiers.ModifierId;

/**
 * Builder for recipes to add or remove a modifier from a set in persistent data
 */
public class ModifierSetWorktableRecipeBuilder extends AbstractSizedIngredientRecipeBuilder<ModifierSetWorktableRecipeBuilder> {
  private final Identifier dataKey;
  private IJsonPredicate<ModifierId> modifierPredicate = ModifierPredicate.ANY;
  private final boolean addToSet;
  private Ingredient tools = AbstractWorktableRecipe.DEFAULT_TOOLS;
  private boolean allowTraits = false;

  /**
   * Creates a new recipe for adding to a set
   */
  public static ModifierSetWorktableRecipeBuilder setAdding(Identifier dataKey) {
    return new ModifierSetWorktableRecipeBuilder(dataKey, true);
  }

  /**
   * Creates a new recipe for removing from a set
   */
  public static ModifierSetWorktableRecipeBuilder setRemoving(Identifier dataKey) {
    return new ModifierSetWorktableRecipeBuilder(dataKey, false);
  }

  /**
   * Sets the tool requirement for this recipe
   */
  public ModifierSetWorktableRecipeBuilder setTools(Ingredient ingredient) {
    this.tools = ingredient;
    return this;
  }

  /**
   * Sets the tool requirement for this recipe
   */
  public ModifierSetWorktableRecipeBuilder setTools(TagKey<Item> tag) {
    return this.setTools(slimeknights.tconstruct.library.recipe.ingredient.LegacyIngredientType.ofTag(tag));
  }

  /**
   * Sets the recipe to allow traits
   */
  public ModifierSetWorktableRecipeBuilder allowTraits() {
    allowTraits = true;
    return this;
  }

  @Override
  public void save(RecipeOutput consumer) {
    save(consumer, dataKey);
  }

  @Override
  public void save(RecipeOutput consumer, Identifier id) {
    if (inputs.isEmpty()) {
      throw new IllegalStateException("Must have at least one ingredient");
    }
    if (tools == slimeknights.mantle.recipe.ingredient.EmptyIngredient.VANILLA) {
      throw new IllegalStateException("Tools cannot be empty");
    }
    var key = recipeKey(id);
    consumer.accept(key, new ModifierSetWorktableRecipe(id, dataKey, inputs, tools, modifierPredicate, addToSet, allowTraits), buildOptionalAdvancement(key, "modifiers"));
  }

  private ModifierSetWorktableRecipeBuilder(final Identifier dataKey, final boolean addToSet) {
    this.dataKey = dataKey;
    this.addToSet = addToSet;
  }

  private ModifierSetWorktableRecipeBuilder(final Identifier dataKey, final IJsonPredicate<ModifierId> modifierPredicate, final boolean addToSet, final Ingredient tools, final boolean allowTraits) {
    this.dataKey = dataKey;
    this.modifierPredicate = modifierPredicate;
    this.addToSet = addToSet;
    this.tools = tools;
    this.allowTraits = allowTraits;
  }

  /**
   * @return {@code this}.
   */
  public ModifierSetWorktableRecipeBuilder modifierPredicate(final IJsonPredicate<ModifierId> modifierPredicate) {
    this.modifierPredicate = modifierPredicate;
    return this;
  }
}

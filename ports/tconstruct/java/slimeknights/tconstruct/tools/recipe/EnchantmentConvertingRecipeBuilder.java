package slimeknights.tconstruct.tools.recipe;

import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.json.predicate.modifier.ModifierPredicate;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.recipe.worktable.AbstractSizedIngredientRecipeBuilder;

/**
 * Builder for an enchantment converting recipe
 */
public class EnchantmentConvertingRecipeBuilder extends AbstractSizedIngredientRecipeBuilder<EnchantmentConvertingRecipeBuilder> {
  private final String name;
  private final boolean matchBook;
  private boolean returnInput = false;
  private IJsonPredicate<ModifierId> modifierPredicate = ModifierPredicate.ANY;

  public EnchantmentConvertingRecipeBuilder returnInput() {
    returnInput = true;
    return this;
  }

  @Override
  public void save(RecipeOutput consumer) {
    save(consumer, TConstruct.getResource(name));
  }

  @Override
  public void save(RecipeOutput consumer, Identifier id) {
    if (inputs.isEmpty()) {
      throw new IllegalStateException("Must have at least one input");
    }
    var key = recipeKey(id);
    consumer.accept(key, new EnchantmentConvertingRecipe(id, name, inputs, matchBook, returnInput, modifierPredicate), buildOptionalAdvancement(key, "modifiers"));
  }

  private EnchantmentConvertingRecipeBuilder(final String name, final boolean matchBook) {
    this.name = name;
    this.matchBook = matchBook;
  }

  public static EnchantmentConvertingRecipeBuilder converting(final String name, final boolean matchBook) {
    return new EnchantmentConvertingRecipeBuilder(name, matchBook);
  }

  /**
   * @return {@code this}.
   */
  public EnchantmentConvertingRecipeBuilder modifierPredicate(final IJsonPredicate<ModifierId> modifierPredicate) {
    this.modifierPredicate = modifierPredicate;
    return this;
  }
}

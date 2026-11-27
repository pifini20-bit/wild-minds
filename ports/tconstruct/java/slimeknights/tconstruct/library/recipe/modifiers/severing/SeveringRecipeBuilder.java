package slimeknights.tconstruct.library.recipe.modifiers.severing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.recipe.data.AbstractRecipeBuilder;
import slimeknights.mantle.recipe.helper.ItemOutput;
import slimeknights.mantle.recipe.ingredient.EntityIngredient;
import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * Builder for entity melting recipes
 */
public class SeveringRecipeBuilder extends AbstractRecipeBuilder<SeveringRecipeBuilder> {
  private final EntityIngredient ingredient;
  private final ItemOutput output;
  private float baseChance = 0.05F;
  private float lootingBonus = 0.01F;
  @Nullable
  private ItemOutput childOutput = null;

  /**
   * Creates a new builder from an item
   */
  public static SeveringRecipeBuilder severing(EntityIngredient ingredient, ItemLike output) {
    return SeveringRecipeBuilder.severing(ingredient, ItemOutput.fromItem(output));
  }

  /**
   * Doubles the drop chances for this rare mob
   */
  public SeveringRecipeBuilder rareMob() {
    baseChance = 0.1F;
    lootingBonus = 0.02F;
    return this;
  }

  /**
   * Makes this an ageable severing recipe with no child output
   * @return  Builder instance
   */
  public SeveringRecipeBuilder noChildOutput() {
    return setChildOutput(ItemOutput.EMPTY);
  }

  @Override
  public void save(RecipeOutput consumer) {
    save(consumer, BuiltInRegistries.ITEM.getKey(output.get().getItem()));
  }

  @Override
  public void save(RecipeOutput consumer, Identifier id) {
    var key = recipeKey(id);
    if (childOutput != null) {
      consumer.accept(key, new AgeableSeveringRecipe(id, ingredient, output, childOutput, baseChance, lootingBonus), this.buildOptionalAdvancement(key, "severing"));
    } else {
      consumer.accept(key, new SeveringRecipe(id, ingredient, output, baseChance, lootingBonus), this.buildOptionalAdvancement(key, "severing"));
    }
  }

  /**
   * @return {@code this}.
   */
  public SeveringRecipeBuilder setBaseChance(final float baseChance) {
    this.baseChance = baseChance;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public SeveringRecipeBuilder setLootingBonus(final float lootingBonus) {
    this.lootingBonus = lootingBonus;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public SeveringRecipeBuilder setChildOutput(@Nullable final ItemOutput childOutput) {
    this.childOutput = childOutput;
    return this;
  }

  private SeveringRecipeBuilder(final EntityIngredient ingredient, final ItemOutput output) {
    this.ingredient = ingredient;
    this.output = output;
  }

  public static SeveringRecipeBuilder severing(final EntityIngredient ingredient, final ItemOutput output) {
    return new SeveringRecipeBuilder(ingredient, output);
  }
}

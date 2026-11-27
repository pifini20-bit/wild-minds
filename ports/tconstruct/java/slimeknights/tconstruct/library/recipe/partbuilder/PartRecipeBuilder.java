package slimeknights.tconstruct.library.recipe.partbuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.recipe.data.AbstractRecipeBuilder;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import java.util.function.Consumer;

/**
 * Builder for a material item part crafting recipe
 */
public class PartRecipeBuilder extends AbstractRecipeBuilder<PartRecipeBuilder> {
  private final IMaterialItem output;
  private final int outputAmount;
  private int cost = 1;
  private Identifier pattern = null;
  private Ingredient patternItem = IPartBuilderRecipe.DEFAULT_PATTERNS;
  private boolean allowUncraftable = false;

  /**
   * Creates a new part recipe that outputs a single item
   * @param output  Output item
   * @return  Builder instance
   */
  public static PartRecipeBuilder partRecipe(IMaterialItem output) {
    return partRecipe(output, 1);
  }

  @Override
  public void save(RecipeOutput consumerIn) {
    this.save(consumerIn, BuiltInRegistries.ITEM.getKey(this.output.asItem()));
  }

  @Override
  public void save(RecipeOutput consumerIn, Identifier id) {
    if (this.outputAmount <= 0) {
      throw new IllegalStateException("recipe " + id + " must output at least 1");
    }
    if (this.cost <= 0) {
      throw new IllegalStateException("recipe " + id + " has no cost associated with it");
    }
    if (this.pattern == null) {
      throw new IllegalStateException("recipe " + id + " has no pattern associated with it");
    }
    var key = recipeKey(id);
    consumerIn.accept(key, new PartRecipe(id, group, new Pattern(pattern), patternItem, cost, allowUncraftable, output, outputAmount), this.buildOptionalAdvancement(key, "parts"));
  }

  private PartRecipeBuilder(final IMaterialItem output, final int outputAmount) {
    this.output = output;
    this.outputAmount = outputAmount;
  }

  public static PartRecipeBuilder partRecipe(final IMaterialItem output, final int outputAmount) {
    return new PartRecipeBuilder(output, outputAmount);
  }

  /**
   * @return {@code this}.
   */
  public PartRecipeBuilder setCost(final int cost) {
    this.cost = cost;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public PartRecipeBuilder setPattern(final Identifier pattern) {
    this.pattern = pattern;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public PartRecipeBuilder setPatternItem(final Ingredient patternItem) {
    this.patternItem = patternItem;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public PartRecipeBuilder setAllowUncraftable(final boolean allowUncraftable) {
    this.allowUncraftable = allowUncraftable;
    return this;
  }
}

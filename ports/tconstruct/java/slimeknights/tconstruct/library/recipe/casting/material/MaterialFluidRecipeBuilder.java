package slimeknights.tconstruct.library.recipe.casting.material;

import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import com.wildminds.port.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.recipe.data.AbstractRecipeBuilder;
import slimeknights.mantle.recipe.ingredient.FluidIngredient;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import javax.annotation.Nullable;
import static slimeknights.tconstruct.library.recipe.melting.IMeltingRecipe.getTemperature;

/**
 * Builder to make parts and composites castable
 */
public class MaterialFluidRecipeBuilder extends AbstractRecipeBuilder<MaterialFluidRecipeBuilder> {
  /**
   * Output material ID
   */
  private final MaterialVariantId outputId;
  /**
   * Fluid used for casting
   */
  private FluidIngredient fluid = FluidIngredient.EMPTY;
  /**
   * Temperature for cooling time calculations
   */
  private int temperature = -1;
  /**
   * Material base for composite
   */
  @Nullable
  private MaterialVariantId inputId;
  /**
   * If true, hide this recipe from in-game books
   */
  private boolean hideInBook = false;

  /**
   * Sets the fluid for this recipe, and cooling time if unset.
   * @param fluidStack  Fluid input
   * @return  Builder instance
   */
  public MaterialFluidRecipeBuilder setFluidAndTemp(FluidStack fluidStack) {
    this.fluid = FluidIngredient.of(fluidStack);
    if (this.temperature == -1) {
      this.temperature = getTemperature(fluidStack);
    }
    return this;
  }

  /**
   * Sets the fluid for this recipe, and cooling time
   * @param tagIn   Tag<Fluid> instance
   * @param amount  Fluid amount
   */
  public MaterialFluidRecipeBuilder setFluid(TagKey<Fluid> tagIn, int amount) {
    setFluid(FluidIngredient.of(tagIn, amount));
    return this;
  }

  @Override
  public void save(RecipeOutput consumer) {
    save(consumer, outputId.getId());
  }

  @Override
  public void save(RecipeOutput consumer, Identifier id) {
    if (this.fluid == FluidIngredient.EMPTY) {
      throw new IllegalStateException("Material fluid recipes require a fluid input");
    }
    if (this.temperature < 0) {
      throw new IllegalStateException("Temperature is too low, must be at least 0");
    }
    var key = recipeKey(id);
    var advancement = this.buildOptionalAdvancement(key, "materials");
    consumer.accept(key, new MaterialFluidRecipe(id, fluid, temperature, inputId, outputId, hideInBook), advancement);
  }

  /**
   * Creates a new {@code MaterialFluidRecipeBuilder} instance.
   *
   * @param outputId Output material ID
   */
  private MaterialFluidRecipeBuilder(final MaterialVariantId outputId) {
    this.outputId = outputId;
  }

  /**
   * Creates a new {@code MaterialFluidRecipeBuilder} instance.
   *
   * @param outputId Output material ID
   */
  public static MaterialFluidRecipeBuilder material(final MaterialVariantId outputId) {
    return new MaterialFluidRecipeBuilder(outputId);
  }

  /**
   * Fluid used for casting
   * @return {@code this}.
   */
  public MaterialFluidRecipeBuilder setFluid(final FluidIngredient fluid) {
    this.fluid = fluid;
    return this;
  }

  /**
   * Temperature for cooling time calculations
   * @return {@code this}.
   */
  public MaterialFluidRecipeBuilder setTemperature(final int temperature) {
    this.temperature = temperature;
    return this;
  }

  /**
   * Material base for composite
   * @return {@code this}.
   */
  public MaterialFluidRecipeBuilder setInputId(@Nullable final MaterialVariantId inputId) {
    this.inputId = inputId;
    return this;
  }

  /**
   * If true, hide this recipe from in-game books
   * @return {@code this}.
   */
  public MaterialFluidRecipeBuilder setHideInBook(final boolean hideInBook) {
    this.hideInBook = hideInBook;
    return this;
  }
}

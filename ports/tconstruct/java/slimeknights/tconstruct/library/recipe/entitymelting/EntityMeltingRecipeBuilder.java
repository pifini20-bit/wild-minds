package slimeknights.tconstruct.library.recipe.entitymelting;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import com.wildminds.port.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.recipe.data.AbstractRecipeBuilder;
import slimeknights.mantle.recipe.helper.FluidOutput;
import slimeknights.mantle.recipe.ingredient.EntityIngredient;

/**
 * Builder for entity melting recipes
 */
public class EntityMeltingRecipeBuilder extends AbstractRecipeBuilder<EntityMeltingRecipeBuilder> {
  private final EntityIngredient ingredient;
  private final FluidOutput output;
  private final int damage;

  /**
   * Creates a new builder
   */
  public static EntityMeltingRecipeBuilder melting(EntityIngredient ingredient, FluidStack output, int damage) {
    return melting(ingredient, FluidOutput.fromStack(output), damage);
  }

  /**
   * Creates a new builder
   */
  public static EntityMeltingRecipeBuilder melting(EntityIngredient ingredient, Fluid fluid, int amount, int damage) {
    return melting(ingredient, FluidOutput.fromFluid(fluid, amount), damage);
  }

  /**
   * Creates a new builder doing 2 damage
   */
  public static EntityMeltingRecipeBuilder melting(EntityIngredient ingredient, Fluid fluid, int amount) {
    return melting(ingredient, fluid, amount, 2);
  }

  /**
   * Creates a new builder doing 2 damage
   */
  public static EntityMeltingRecipeBuilder melting(EntityIngredient ingredient, FluidOutput output) {
    return melting(ingredient, output, 2);
  }

  /**
   * Creates a new builder doing 2 damage
   */
  public static EntityMeltingRecipeBuilder melting(EntityIngredient ingredient, FluidStack output) {
    return melting(ingredient, output, 2);
  }

  @Override
  public void save(RecipeOutput consumer) {
    save(consumer, BuiltInRegistries.FLUID.getKey(output.get().getFluid()));
  }

  @Override
  public void save(RecipeOutput consumer, Identifier id) {
    var key = recipeKey(id);
    var advancement = this.buildOptionalAdvancement(key, "entity_melting");
    consumer.accept(key, new EntityMeltingRecipe(id, ingredient, output, damage), advancement);
  }

  private EntityMeltingRecipeBuilder(final EntityIngredient ingredient, final FluidOutput output, final int damage) {
    this.ingredient = ingredient;
    this.output = output;
    this.damage = damage;
  }

  public static EntityMeltingRecipeBuilder melting(final EntityIngredient ingredient, final FluidOutput output, final int damage) {
    return new EntityMeltingRecipeBuilder(ingredient, output, damage);
  }
}

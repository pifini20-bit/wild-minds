package slimeknights.tconstruct.library.recipe.casting.material;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.mantle.recipe.data.AbstractRecipeBuilder;
import slimeknights.mantle.recipe.helper.TypeAwareRecipeSerializer;
import slimeknights.tconstruct.library.json.predicate.material.MaterialPredicate;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;

/**
 * Builder for {@link PartSwapCastingRecipe}
 */
public class PartSwapCastingRecipeBuilder extends AbstractRecipeBuilder<PartSwapCastingRecipeBuilder> {
  private final Ingredient tools;
  private final int itemCost;
  private final TypeAwareRecipeSerializer<PartSwapCastingRecipe> recipeSerializer;
  private int index = 0;
  private IJsonPredicate<MaterialVariantId> allowedMaterials = MaterialPredicate.ANY;

  /**
   * Creates a new part swapping recipe
   * @param tools     List of tools
   * @param itemCost  Amount needed to cast to swap
   * @return  Builder instance
   */
  public static PartSwapCastingRecipeBuilder basinRecipe(Ingredient tools, int itemCost) {
    return castingRecipe(tools, itemCost, TinkerSmeltery.typeAware(TinkerRecipeTypes.CASTING_BASIN, TinkerSmeltery.basinPartSwappingSerializer));
  }

  /**
   * Creates a new part swapping recipe
   * @param itemCost  Amount needed to cast to swap
   * @return  Builder instance
   */
  public static PartSwapCastingRecipeBuilder tableRecipe(Ingredient tools, int itemCost) {
    return castingRecipe(tools, itemCost, TinkerSmeltery.typeAware(TinkerRecipeTypes.CASTING_TABLE, TinkerSmeltery.tablePartSwappingSerializer));
  }

  @SuppressWarnings("deprecation")
  @Override
  public void save(RecipeOutput consumer) {
    save(consumer, BuiltInRegistries.ITEM.getKey(tools.items().findFirst().orElseThrow().value()));
  }

  @Override
  public void save(RecipeOutput consumer, Identifier id) {
    var key = recipeKey(id);
    consumer.accept(key, new PartSwapCastingRecipe(recipeSerializer, id, group, tools, itemCost, index, allowedMaterials), this.buildOptionalAdvancement(key, "materials"));
  }

  private PartSwapCastingRecipeBuilder(final Ingredient tools, final int itemCost, final TypeAwareRecipeSerializer<PartSwapCastingRecipe> recipeSerializer) {
    this.tools = tools;
    this.itemCost = itemCost;
    this.recipeSerializer = recipeSerializer;
  }

  public static PartSwapCastingRecipeBuilder castingRecipe(final Ingredient tools, final int itemCost, final TypeAwareRecipeSerializer<PartSwapCastingRecipe> recipeSerializer) {
    return new PartSwapCastingRecipeBuilder(tools, itemCost, recipeSerializer);
  }

  /**
   * @return {@code this}.
   */
  public PartSwapCastingRecipeBuilder index(final int index) {
    this.index = index;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public PartSwapCastingRecipeBuilder setAllowedMaterials(final IJsonPredicate<MaterialVariantId> allowedMaterials) {
    this.allowedMaterials = allowedMaterials;
    return this;
  }
}

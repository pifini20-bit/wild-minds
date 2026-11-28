package slimeknights.tconstruct.library.recipe.casting.material;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.mantle.recipe.data.AbstractRecipeBuilder;
import slimeknights.mantle.recipe.helper.TypeAwareRecipeSerializer;
import slimeknights.tconstruct.library.json.predicate.material.MaterialPredicate;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import javax.annotation.Nullable;

/**
 * Builder for a composite part recipe, should exist for each part
 */
public class CompositeCastingRecipeBuilder extends AbstractRecipeBuilder<CompositeCastingRecipeBuilder> {
  private final IMaterialItem result;
  private final int itemCost;
  @Nullable
  private MaterialStatsId castingStatConflict = null;
  private final TypeAwareRecipeSerializer<? extends CompositeCastingRecipe> serializer;
  private IJsonPredicate<MaterialVariantId> allowedMaterials = MaterialPredicate.ANY;

  public static CompositeCastingRecipeBuilder basin(IMaterialItem result, int itemCost) {
    return composite(result, itemCost, TinkerSmeltery.typeAware(TinkerRecipeTypes.CASTING_BASIN, TinkerSmeltery.basinCompositeSerializer));
  }

  public static CompositeCastingRecipeBuilder table(IMaterialItem result, int itemCost) {
    return composite(result, itemCost, TinkerSmeltery.typeAware(TinkerRecipeTypes.CASTING_TABLE, TinkerSmeltery.tableCompositeSerializer));
  }

  @Override
  public void save(RecipeOutput consumer) {
    save(consumer, BuiltInRegistries.ITEM.getKey(result.asItem()));
  }

  @Override
  public void save(RecipeOutput consumer, Identifier id) {
    var key = recipeKey(id);
    consumer.accept(key, new CompositeCastingRecipe(serializer, id, group, itemCost, result, allowedMaterials, castingStatConflict), this.buildOptionalAdvancement(key, "casting"));
  }

  private CompositeCastingRecipeBuilder(final IMaterialItem result, final int itemCost, final TypeAwareRecipeSerializer<? extends CompositeCastingRecipe> serializer) {
    this.result = result;
    this.itemCost = itemCost;
    this.serializer = serializer;
  }

  public static CompositeCastingRecipeBuilder composite(final IMaterialItem result, final int itemCost, final TypeAwareRecipeSerializer<? extends CompositeCastingRecipe> serializer) {
    return new CompositeCastingRecipeBuilder(result, itemCost, serializer);
  }

  /**
   * @return {@code this}.
   */
  public CompositeCastingRecipeBuilder castingStatConflict(@Nullable final MaterialStatsId castingStatConflict) {
    this.castingStatConflict = castingStatConflict;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public CompositeCastingRecipeBuilder allowedMaterials(final IJsonPredicate<MaterialVariantId> allowedMaterials) {
    this.allowedMaterials = allowedMaterials;
    return this;
  }
}

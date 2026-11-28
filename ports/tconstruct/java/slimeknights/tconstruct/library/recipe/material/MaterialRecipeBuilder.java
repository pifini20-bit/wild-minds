package slimeknights.tconstruct.library.recipe.material;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.recipe.data.AbstractRecipeBuilder;
import slimeknights.mantle.recipe.helper.ItemOutput;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;

/**
 * Builder for a recipe to determine the material from an input
 */
public class MaterialRecipeBuilder extends AbstractRecipeBuilder<MaterialRecipeBuilder> {
  private final MaterialVariantId material;
  private Ingredient ingredient = slimeknights.tconstruct.library.recipe.casting.AbstractCastingRecipe.EMPTY_INGREDIENT;
  private int value = 1;
  private int needed = 1;
  private ItemOutput leftover = ItemOutput.EMPTY;

  /**
   * Sets the input ingredient for this material recipe
   * @param tag  Tag input
   * @return  Builder instance
   */
  public MaterialRecipeBuilder setIngredient(TagKey<Item> tag) {
    return this.setIngredient(slimeknights.tconstruct.library.recipe.ingredient.LegacyIngredientType.ofTag(tag));
  }

  /**
   * Sets the input ingredient for this material recipe
   * @param item  Item input
   * @return  Builder instance
   */
  public MaterialRecipeBuilder setIngredient(ItemLike item) {
    return this.setIngredient(Ingredient.of(item));
  }

  /**
   * Sets the input ingredient for this material recipe
   * @param ingredient  Ingredient input
   * @return  Builder instance
   */
  public MaterialRecipeBuilder setIngredient(Ingredient ingredient) {
    this.ingredient = ingredient;
    return this;
  }

  @Override
  public void save(RecipeOutput consumerIn) {
    this.save(consumerIn, material.getId());
  }

  @Override
  public void save(RecipeOutput consumerIn, Identifier id) {
    if (this.material == null) {
      throw new IllegalStateException("recipe " + id + " has no material associated with it");
    }
    if (this.ingredient == slimeknights.tconstruct.library.recipe.casting.AbstractCastingRecipe.EMPTY_INGREDIENT) {
      throw new IllegalStateException("recipe " + id + " must have ingredient set");
    }
    if (this.value <= 0) {
      throw new IllegalStateException("recipe " + id + " has no value associated with it");
    }
    if (this.needed <= 0) {
      throw new IllegalStateException("recipe " + id + " has no needed associated with it");
    }
    var key = recipeKey(id);
    var advancement = this.buildOptionalAdvancement(key, "materials");
    consumerIn.accept(key, new MaterialRecipe(id, group, ingredient, value, needed, material, leftover), advancement);
  }

  private MaterialRecipeBuilder(final MaterialVariantId material) {
    this.material = material;
  }

  public static MaterialRecipeBuilder materialRecipe(final MaterialVariantId material) {
    return new MaterialRecipeBuilder(material);
  }

  /**
   * @return {@code this}.
   */
  public MaterialRecipeBuilder setValue(final int value) {
    this.value = value;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public MaterialRecipeBuilder setNeeded(final int needed) {
    this.needed = needed;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public MaterialRecipeBuilder setLeftover(final ItemOutput leftover) {
    this.leftover = leftover;
    return this;
  }
}

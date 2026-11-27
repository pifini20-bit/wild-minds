package slimeknights.tconstruct.library.recipe.partbuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import java.util.List;

/**
 * Part builder recipe for JEI display with full control over display.
 */
public class DisplayPartRecipe implements IDisplayPartBuilderRecipe {
  /**
   * ID of recipe; should generally match a real recipe JSON
   */
  private final Identifier id;
  /**
   * Material variant for name display
   */
  private final MaterialVariant material;
  /**
   * Pattern button input
   */
  private final Pattern pattern;
  /**
   * Pattern item input
   */
  private final List<ItemStack> patternItems;
  /**
   * Recipe material cost
   */
  private final int cost;
  /**
   * List of items to display for the material
   */
  private final List<ItemStack> materialItems;
  /**
   * List of items to display for the result
   */
  private final List<ItemStack> resultItems;

  /* Required part builder methods */
  @Override
  public boolean partialMatch(IPartBuilderContainer inv) {
    throw new UnsupportedOperationException();
  }

  /**
   * @deprecated needed to implement the interface, not meant to be used
   */
  @Override
  @Deprecated
  @Internal
  public boolean matches(IPartBuilderContainer pContainer, Level pLevel) {
    throw new UnsupportedOperationException();
  }

  @Override
  public ItemStack assemble(IPartBuilderContainer inv) {
    throw new UnsupportedOperationException();
  }

  @Override
  public RecipeSerializer<? extends Recipe<IPartBuilderContainer>> getSerializer() {
    throw new UnsupportedOperationException();
  }

  /**
   * Creates a new {@code DisplayPartRecipe} instance.
   *
   * @param id ID of recipe; should generally match a real recipe JSON
   * @param material Material variant for name display
   * @param pattern Pattern button input
   * @param patternItems Pattern item input
   * @param cost Recipe material cost
   * @param materialItems List of items to display for the material
   * @param resultItems List of items to display for the result
   */
  public DisplayPartRecipe(final Identifier id, final MaterialVariant material, final Pattern pattern, final List<ItemStack> patternItems, final int cost, final List<ItemStack> materialItems, final List<ItemStack> resultItems) {
    this.id = id;
    this.material = material;
    this.pattern = pattern;
    this.patternItems = patternItems;
    this.cost = cost;
    this.materialItems = materialItems;
    this.resultItems = resultItems;
  }

  /**
   * ID of recipe; should generally match a real recipe JSON
   */
  public Identifier getId() {
    return this.id;
  }

  /**
   * Material variant for name display
   */
  public MaterialVariant getMaterial() {
    return this.material;
  }

  /**
   * Pattern button input
   */
  public Pattern getPattern() {
    return this.pattern;
  }

  /**
   * Pattern item input
   */
  public List<ItemStack> getPatternItems() {
    return this.patternItems;
  }

  /**
   * Recipe material cost
   */
  public int getCost() {
    return this.cost;
  }

  /**
   * List of items to display for the material
   */
  public List<ItemStack> getMaterialItems() {
    return this.materialItems;
  }

  /**
   * List of items to display for the result
   */
  public List<ItemStack> getResultItems() {
    return this.resultItems;
  }
}

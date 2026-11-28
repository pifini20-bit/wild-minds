package slimeknights.tconstruct.library.recipe.modifiers.adding;

import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.recipe.ingredient.SizedIngredient;
import slimeknights.tconstruct.library.json.IntRange;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.SlotType.SlotCount;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

/**
 * Recipe instance to return in JEI from recipes that contain multiple display recipes
 */
public class DisplayModifierRecipe implements IDisplayModifierRecipe {
  @Nullable
  private final Identifier recipeId;
  private final List<List<ItemStack>> inputs;
  private final List<ItemStack> toolWithoutModifier;
  private final List<ItemStack> toolWithModifier;
  private final ModifierEntry displayResult;
  private final IntRange level;
  @Nullable
  private final SlotCount slots;
  private final List<SlotCount> resultSlots;
  private final boolean incremental;

  /**
   * @deprecated use {@link #builder()}
   */
  @Deprecated(forRemoval = true)
  public DisplayModifierRecipe(@Nullable Identifier id, List<SizedIngredient> inputs, List<ItemStack> toolWithoutModifier, List<ItemStack> toolWithModifier, ModifierEntry displayResult, IntRange level, @Nullable SlotCount slots, List<SlotCount> resultSlots) {
    this(id, resolve(inputs), toolWithoutModifier, toolWithModifier, displayResult, level, slots, resultSlots, false);
  }

  /**
   * @deprecated use {@link #builder()}
   */
  @Deprecated(forRemoval = true)
  public DisplayModifierRecipe(List<SizedIngredient> inputs, List<ItemStack> toolWithoutModifier, List<ItemStack> toolWithModifier, ModifierEntry displayResult, IntRange level, @Nullable SlotCount slots, List<SlotCount> resultSlots) {
    this(null, inputs, toolWithoutModifier, toolWithModifier, displayResult, level, slots, resultSlots);
  }

  /**
   * @deprecated use {@link #builder()}
   */
  @Deprecated(forRemoval = true)
  public DisplayModifierRecipe(List<SizedIngredient> inputs, List<ItemStack> toolWithoutModifier, List<ItemStack> toolWithModifier, ModifierEntry displayResult, IntRange level, @Nullable SlotCount slots) {
    this(inputs, toolWithoutModifier, toolWithModifier, displayResult, level, slots, List.of());
  }

  @Override
  public int getInputCount() {
    return inputs.size();
  }

  @Override
  public List<ItemStack> getDisplayItems(int slot) {
    if (slot >= 0 && slot < inputs.size()) {
      return inputs.get(slot);
    }
    return Collections.emptyList();
  }

  /**
   * Creates a new builder instance
   */
  public static Builder builder() {
    return new Builder();
  }

  /**
   * Resolves a list of sized ingredients into a list of item stack lists
   */
  private static List<List<ItemStack>> resolve(List<SizedIngredient> ingredients) {
    return ingredients.stream().map(ingredient -> AbstractModifierRecipe.getDisplayStacks(ingredient.getIngredient(), ingredient.getAmountNeeded(), com.wildminds.port.neoforged.compat.Contexts.EMPTY_MAP)).toList();
  }


  /**
   * Builder for creating a display recipe
   */
  public static class Builder {
    private ModifierEntry result = ModifierEntry.EMPTY;
    @Nullable
    private Identifier id = null;
    private List<List<ItemStack>> inputs = List.of();
    private List<ItemStack> toolWithoutModifier = List.of();
    private List<ItemStack> toolWithModifier = List.of();
    private IntRange level = ModifierEntry.VALID_LEVEL;
    @Nullable
    private SlotCount slots = null;
    private List<SlotCount> resultSlots = List.of();
    private boolean incremental = false;

    /**
     * Creates a copy of this builder with the same properties
     */
    public Builder copy() {
      Builder copy = new Builder();
      copy.id = this.id;
      copy.inputs = this.inputs;
      copy.toolWithoutModifier = this.toolWithoutModifier;
      copy.toolWithModifier = this.toolWithModifier;
      copy.level = this.level;
      copy.slots = this.slots;
      copy.result = this.result;
      copy.resultSlots = this.resultSlots;
      copy.incremental = this.incremental;
      return copy;
    }

    /**
     * Sets the inputs to a list of ingredients
     */
    public Builder ingredients(List<SizedIngredient> inputs) {
      return inputs(resolve(inputs));
    }

    /**
     * Sets this display recipe to be incremental
     */
    public Builder incremental() {
      return incremental(true);
    }

    /**
     * Builds the final recipe
     */
    public DisplayModifierRecipe build() {
      if (result == ModifierEntry.EMPTY) {
        throw new IllegalStateException("Must set result");
      }
      if (inputs.isEmpty()) {
        throw new IllegalStateException("Must set inputs");
      }
      if (toolWithoutModifier.isEmpty()) {
        throw new IllegalStateException("Must set tools without modifier");
      }
      if (toolWithModifier.isEmpty()) {
        throw new IllegalStateException("Must set tools with modifier");
      }
      return new DisplayModifierRecipe(id, inputs, toolWithoutModifier, toolWithModifier, result, level, slots, resultSlots, incremental);
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder result(final ModifierEntry result) {
      this.result = result;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder id(@Nullable final Identifier id) {
      this.id = id;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder inputs(final List<List<ItemStack>> inputs) {
      this.inputs = inputs;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder toolWithoutModifier(final List<ItemStack> toolWithoutModifier) {
      this.toolWithoutModifier = toolWithoutModifier;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder toolWithModifier(final List<ItemStack> toolWithModifier) {
      this.toolWithModifier = toolWithModifier;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder level(final IntRange level) {
      this.level = level;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder slots(@Nullable final SlotCount slots) {
      this.slots = slots;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder resultSlots(final List<SlotCount> resultSlots) {
      this.resultSlots = resultSlots;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public DisplayModifierRecipe.Builder incremental(final boolean incremental) {
      this.incremental = incremental;
      return this;
    }

    private Builder() {
    }
  }

  private DisplayModifierRecipe(@Nullable final Identifier recipeId, final List<List<ItemStack>> inputs, final List<ItemStack> toolWithoutModifier, final List<ItemStack> toolWithModifier, final ModifierEntry displayResult, final IntRange level, @Nullable final SlotCount slots, final List<SlotCount> resultSlots, final boolean incremental) {
    this.recipeId = recipeId;
    this.inputs = inputs;
    this.toolWithoutModifier = toolWithoutModifier;
    this.toolWithModifier = toolWithModifier;
    this.displayResult = displayResult;
    this.level = level;
    this.slots = slots;
    this.resultSlots = resultSlots;
    this.incremental = incremental;
  }

  @Nullable
  public Identifier getRecipeId() {
    return this.recipeId;
  }

  public List<ItemStack> getToolWithoutModifier() {
    return this.toolWithoutModifier;
  }

  public List<ItemStack> getToolWithModifier() {
    return this.toolWithModifier;
  }

  public ModifierEntry getDisplayResult() {
    return this.displayResult;
  }

  public IntRange getLevel() {
    return this.level;
  }

  @Nullable
  public SlotCount getSlots() {
    return this.slots;
  }

  public List<SlotCount> getResultSlots() {
    return this.resultSlots;
  }

  public boolean isIncremental() {
    return this.incremental;
  }
}

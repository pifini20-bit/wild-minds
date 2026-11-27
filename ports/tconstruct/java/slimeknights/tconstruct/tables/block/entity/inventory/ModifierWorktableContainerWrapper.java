package slimeknights.tconstruct.tables.block.entity.inventory;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.recipe.ITinkerableContainer;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tables.block.entity.table.ModifierWorktableBlockEntity;
import javax.annotation.Nullable;
import static slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity.TINKER_SLOT;

public class ModifierWorktableContainerWrapper implements ITinkerableContainer.Mutable {
  private final ModifierWorktableBlockEntity worktable;
  @Nullable
  private Player player;
  /**
   * Cached tool instance to save lookup effort
   */
  @Nullable
  private ToolStack tool;

  /**
   * Clears the cached inputs
   */
  public void refreshInput(int slot) {
    if (slot == TINKER_SLOT) {
      tool = null;
    }
  }

  @Override
  public ItemStack getTinkerableStack() {
    return worktable.getItem(ModifierWorktableBlockEntity.TINKER_SLOT);
  }

  @Override
  public ToolStack getTinkerable() {
    if (tool == null) {
      tool = ToolStack.from(getTinkerableStack());
    }
    return tool;
  }

  @Override
  public ItemStack getInput(int index) {
    return worktable.getItem(index + ModifierWorktableBlockEntity.INPUT_START);
  }

  @Override
  public int getInputCount() {
    return ModifierWorktableBlockEntity.INPUT_COUNT;
  }

  @Override
  public void setInput(int index, ItemStack stack) {
    if (index >= 0 && index < ModifierWorktableBlockEntity.INPUT_COUNT) {
      this.worktable.setItem(index + ModifierWorktableBlockEntity.INPUT_START, stack);
    }
  }

  @Override
  public void giveItem(ItemStack stack) {
    if (player != null) {
      player.getInventory().placeItemBackInInventory(stack);
    }
  }

  public ModifierWorktableContainerWrapper(final ModifierWorktableBlockEntity worktable) {
    this.worktable = worktable;
  }

  public void setPlayer(@Nullable final Player player) {
    this.player = player;
  }
}

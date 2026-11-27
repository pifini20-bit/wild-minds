package slimeknights.mantle.recipe.container;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Implementation of {@link ISingleStackContainer} to wrap another {@link IInventory}
 */
public class InventorySlotWrapper implements ISingleStackContainer {
  private final Container parent;
  private final int index;

  @Override
  public ItemStack getStack() {
    return parent.getItem(index);
  }

  public InventorySlotWrapper(final Container parent, final int index) {
    this.parent = parent;
    this.index = index;
  }
}

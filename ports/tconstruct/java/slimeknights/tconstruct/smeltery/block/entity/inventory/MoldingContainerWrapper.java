package slimeknights.tconstruct.smeltery.block.entity.inventory;

import net.minecraft.world.item.ItemStack;
import com.wildminds.port.neoforged.neoforge.items.IItemHandler;
import slimeknights.tconstruct.library.recipe.molding.IMoldingContainer;

/**
 * Wrapper around an item handler for the sake of use as a molding inventory
 */
public class MoldingContainerWrapper implements IMoldingContainer {
  private final IItemHandler handler;
  private final int slot;
  private ItemStack pattern = ItemStack.EMPTY;

  @Override
  public ItemStack getMaterial() {
    return handler.getStackInSlot(slot);
  }

  @Override
  public int getContainerSize() {
    return size();
  }

  public MoldingContainerWrapper(final IItemHandler handler, final int slot) {
    this.handler = handler;
    this.slot = slot;
  }

  public ItemStack getPattern() {
    return this.pattern;
  }

  public void setPattern(final ItemStack pattern) {
    this.pattern = pattern;
  }
}

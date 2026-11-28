package slimeknights.tconstruct.library.fluid;

import net.minecraft.world.item.ItemStack;
import com.wildminds.port.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import com.wildminds.port.neoforged.neoforge.fluids.capability.templates.EmptyFluidHandler;

/**
 * Empty fluid handler item instance, usable like {@link EmptyFluidHandler#INSTANCE}
 */
public class EmptyFluidHandlerItem extends EmptyFluidHandler implements IFluidHandlerItem {
  public static final EmptyFluidHandlerItem INSTANCE = new EmptyFluidHandlerItem(ItemStack.EMPTY);
  /**
   * Container reference
   */
  private final ItemStack container;

  /**
   * Creates a new {@code EmptyFluidHandlerItem} instance.
   *
   * @param container Container reference
   */
  public EmptyFluidHandlerItem(final ItemStack container) {
    this.container = container;
  }

  /**
   * Container reference
   */
  public ItemStack getContainer() {
    return this.container;
  }
}

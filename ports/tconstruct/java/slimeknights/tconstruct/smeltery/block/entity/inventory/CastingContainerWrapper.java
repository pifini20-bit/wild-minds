package slimeknights.tconstruct.smeltery.block.entity.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import com.wildminds.port.neoforged.neoforge.fluids.FluidStack;
import slimeknights.tconstruct.library.recipe.casting.ICastingContainer;
import slimeknights.tconstruct.smeltery.block.entity.CastingBlockEntity;
import javax.annotation.Nullable;

/**
 * Provides read only access to the input of a casting table. Prevents extra data from leaking
 */
public class CastingContainerWrapper implements ICastingContainer {
  private final CastingBlockEntity tile;
  private FluidStack fluid;
  private boolean switchSlots = false;

  @Override
  public ItemStack getStack() {
    ItemStack stack = tile.getItem(switchSlots ? CastingBlockEntity.OUTPUT : CastingBlockEntity.INPUT);
    if (!stack.isEmpty() && stack.typeHolder().is(tile.getEmptyCastTag())) {
      return ItemStack.EMPTY;
    }
    return stack;
  }

  @Override
  public Fluid getFluid() {
    return fluid.getFluid();
  }

  @Override
  public FluidStack getFluidStack() {
    return fluid;
  }

  @Nullable
  @Override
  public CompoundTag getFluidTag() {
    return slimeknights.tconstruct.fluids.fluids.PotionFluidType.getLegacyPotionTag(fluid);
  }

  /**
   * Uses the input for input (default)
   */
  public void useInput() {
    switchSlots = false;
  }

  /**
   * Uses the output for input (for multistep casting)
   */
  public void useOutput() {
    switchSlots = true;
  }

  public CastingContainerWrapper(final CastingBlockEntity tile) {
    this.tile = tile;
  }

  public void setFluid(final FluidStack fluid) {
    this.fluid = fluid;
  }
}

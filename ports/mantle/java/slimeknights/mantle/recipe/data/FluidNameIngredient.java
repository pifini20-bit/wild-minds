package slimeknights.mantle.recipe.data;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import com.wildminds.port.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.data.loadable.Loadable;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.recipe.ingredient.FluidIngredient;
import java.util.List;

/**
 * Datagen fluid ingredient to create an ingredient matching a fluid from another mod, should not be used outside datagen
 */
public class FluidNameIngredient extends FluidIngredient {
  private static final RecordLoadable<FluidNameIngredient> LOADABLE = RecordLoadable.create(Loadables.RESOURCE_LOCATION.requiredField("fluid", i -> i.fluidName), IntLoadable.FROM_ONE.requiredField("amount", i -> i.amount), FluidNameIngredient::new);
  private final Identifier fluidName;
  private final int amount;

  @Override
  public Loadable<FluidNameIngredient> loadable() {
    return LOADABLE;
  }

  @Override
  public boolean test(Fluid fluid) {
    throw new UnsupportedOperationException();
  }

  @Override
  public int getAmount(Fluid fluid) {
    return amount;
  }

  @Override
  protected List<FluidStack> getAllFluids() {
    throw new UnsupportedOperationException();
  }

  private FluidNameIngredient(final Identifier fluidName, final int amount) {
    this.fluidName = fluidName;
    this.amount = amount;
  }

  public static FluidNameIngredient of(final Identifier fluidName, final int amount) {
    return new FluidNameIngredient(fluidName, amount);
  }
}

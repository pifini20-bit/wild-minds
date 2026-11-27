package slimeknights.mantle.fluid;

import com.wildminds.port.forge.client.extensions.common.IClientFluidTypeExtensions;
import com.wildminds.port.forge.fluids.FluidType;
import slimeknights.mantle.fluid.texture.ClientInvertedFluidType;

import java.util.function.Consumer;

/** Fluid type adding an extra flipped texture for the in world block */
public class InvertedFluidType extends FluidType {
  public InvertedFluidType(Properties properties) {
    super(properties);
  }

  @Override
  public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
    consumer.accept(new ClientInvertedFluidType(this));
  }
}

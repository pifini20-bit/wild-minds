package slimeknights.tconstruct.fluids;

import com.wildminds.port.neoforged.bus.api.SubscribeEvent;
import com.wildminds.port.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent;

/** Event subscriber for fluid events. */
@SuppressWarnings("unused")
public class FluidEvents {
  @SubscribeEvent
  static void onFurnaceFuel(FurnaceFuelBurnTimeEvent event) {
    if (event.getItemStack().getItem() == TinkerFluids.blazingBlood.asItem()) {
      // 150% efficiency compared to lava bucket, compare to casting blaze rods, which cast into 120%
      event.setBurnTime(30000);
    }
  }
}
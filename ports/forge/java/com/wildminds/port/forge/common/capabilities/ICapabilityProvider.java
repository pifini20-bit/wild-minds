package com.wildminds.port.forge.common.capabilities;

import com.wildminds.port.forge.common.util.LazyOptional;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's ICapabilityProvider. Injected into BlockEntity, Entity and ItemStack (see fabric.mod.json's
 * loom:injected_interfaces), so ported block entities override it as on Forge; item stacks answer through their item.
 */
public interface ICapabilityProvider {
    default <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        return LazyOptional.empty();
    }

    default <T> LazyOptional<T> getCapability(Capability<T> cap) {
        return getCapability(cap, null);
    }
}

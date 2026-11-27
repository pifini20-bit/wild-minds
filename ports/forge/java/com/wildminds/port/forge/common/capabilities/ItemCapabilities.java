package com.wildminds.port.forge.common.capabilities;

import com.wildminds.port.forge.common.extensions.IForgeItem;
import com.wildminds.port.forge.common.util.LazyOptional;
import com.wildminds.port.forge.fluids.capability.wrappers.FluidBucketWrapper;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * An item stack's capabilities (Forge attached them to the stack): what the item's {@code initCapabilities} gives, kept
 * per stack instance; vanilla buckets are fluid containers. Called by the port's ItemStack mixin.
 */
public final class ItemCapabilities {
    private static final Map<ItemStack, ICapabilityProvider> PROVIDERS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ICapabilityProvider NONE = new ICapabilityProvider() {};

    public static <T> LazyOptional<T> get(ItemStack stack, Capability<T> cap, @Nullable Direction side) {
        if (stack.isEmpty()) return LazyOptional.empty();
        if (cap == ForgeCapabilities.FLUID_HANDLER_ITEM && stack.getItem() instanceof BucketItem && !(stack.getItem() instanceof IForgeItem)) {
            return LazyOptional.of(() -> new FluidBucketWrapper(stack)).cast();
        }
        ICapabilityProvider provider = PROVIDERS.computeIfAbsent(stack, s -> {
            if (s.getItem() instanceof IForgeItem item) {
                ICapabilityProvider p = item.initCapabilities(s, null);
                if (p != null) return p;
            }
            return NONE;
        });
        return provider.getCapability(cap, side);
    }

    private ItemCapabilities() {}
}

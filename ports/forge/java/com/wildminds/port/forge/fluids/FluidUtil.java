package com.wildminds.port.forge.fluids;

import com.wildminds.port.forge.common.capabilities.ForgeCapabilities;
import com.wildminds.port.forge.common.util.LazyOptional;
import com.wildminds.port.forge.fluids.capability.IFluidHandler;
import com.wildminds.port.forge.fluids.capability.IFluidHandlerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** The parts of Forge's FluidUtil the ported mods use. */
public final class FluidUtil {
    public static LazyOptional<IFluidHandlerItem> getFluidHandler(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM);
    }

    public static LazyOptional<IFluidHandler> getFluidHandler(Level level, BlockPos pos, @Nullable Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        return be == null ? LazyOptional.empty() : be.getCapability(ForgeCapabilities.FLUID_HANDLER, side);
    }

    public static Optional<FluidStack> getFluidContained(ItemStack container) {
        if (container.isEmpty()) return Optional.empty();
        ItemStack copy = container.copyWithCount(1);
        return getFluidHandler(copy).map(h -> h.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE)).filter(s -> !s.isEmpty());
    }

    /** Pours a held container into a block's tank, or fills it from one; as Forge's interactWithFluidHandler. */
    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, Level level, BlockPos pos, @Nullable Direction side) {
        return getFluidHandler(level, pos, side).map(handler -> interactWithFluidHandler(player, hand, handler)).orElse(false);
    }

    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, IFluidHandler handler) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return false;
        ItemStack one = held.copyWithCount(1);
        Optional<IFluidHandlerItem> item = getFluidHandler(one).resolve();
        if (item.isEmpty()) return false;
        IFluidHandlerItem container = item.get();
        // empty the container into the tank
        FluidStack inside = container.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (!inside.isEmpty()) {
            int accepted = handler.fill(inside, IFluidHandler.FluidAction.SIMULATE);
            if (accepted > 0) {
                FluidStack drained = container.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                if (!drained.isEmpty() && handler.fill(drained, IFluidHandler.FluidAction.SIMULATE) == drained.getAmount()) {
                    handler.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                    replace(player, hand, held, container.getContainer());
                    return true;
                }
            }
        }
        // fill the container from the tank
        for (int t = 0; t < handler.getTanks(); t++) {
            FluidStack available = handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
            if (available.isEmpty()) break;
            ItemStack fresh = held.copyWithCount(1);
            IFluidHandlerItem target = getFluidHandler(fresh).orElse(null);
            if (target == null) return false;
            int filled = target.fill(available, IFluidHandler.FluidAction.EXECUTE);
            if (filled <= 0) continue;
            FluidStack taken = handler.drain(new FluidStack(available, filled), IFluidHandler.FluidAction.EXECUTE);
            if (taken.isEmpty()) continue;
            replace(player, hand, held, target.getContainer());
            return true;
        }
        return false;
    }

    private static void replace(Player player, InteractionHand hand, ItemStack held, ItemStack result) {
        if (player.getAbilities().instabuild) return;
        held.shrink(1);
        if (held.isEmpty()) player.setItemInHand(hand, result);
        else if (!player.getInventory().add(result)) player.drop(result, false);
    }

    private FluidUtil() {}
}

package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.compat.DamageHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells {@code PlayerEvent.BreakSpeed} which position is being mined (NeoForge passes it to getDestroySpeed). */
@Mixin(BlockBehaviour.class)
public abstract class BlockDestroyProgressMixin {
    @Inject(method = "getDestroyProgress", at = @At("HEAD"))
    private void neoport$pos(BlockState state, Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        DamageHooks.BREAK_POS.set(pos);
    }

    @Inject(method = "getDestroyProgress", at = @At("RETURN"))
    private void neoport$clear(BlockState state, Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        DamageHooks.BREAK_POS.remove();
    }
}

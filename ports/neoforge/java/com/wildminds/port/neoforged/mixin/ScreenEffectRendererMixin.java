package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.wildminds.port.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * NeoForge's ScreenEffectRenderer patch, as far as the port's mods use it: {@code RenderBlockScreenEffectEvent} for the
 * block in the player's view (cancelling leaves the screen clear; Tinkers' clear glass). The event has no buffers here.
 */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
    @WrapOperation(method = "submit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;getViewBlockingState(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState neoport$blockOverlay(Player player, Operation<BlockState> original) {
        BlockState state = original.call(player);
        if (state == null) return null;
        var event = new RenderBlockScreenEffectEvent(player, new PoseStack(), RenderBlockScreenEffectEvent.OverlayType.BLOCK, state,
                BlockPos.containing(player.getEyePosition()), null, null);
        return NeoForge.EVENT_BUS.post(event).isCanceled() ? null : state;
    }
}

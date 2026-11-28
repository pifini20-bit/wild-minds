package com.wildminds.port.neoforged.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wildminds.port.neoforged.neoforge.client.event.RenderHandEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's ItemInHandRenderer patch: {@code RenderHandEvent} for each first person hand (cancelling hides it). */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void neoport$renderHand(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand, float attack, ItemStack stack,
            float inverseArmHeight, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (NeoForge.EVENT_BUS.post(new RenderHandEvent(hand, poseStack, collector, light, frameInterp, xRot, attack, inverseArmHeight, stack)).isCanceled()) {
            ci.cancel();
        }
    }
}

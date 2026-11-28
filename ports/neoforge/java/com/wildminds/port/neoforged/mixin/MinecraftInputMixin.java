package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.wildminds.port.neoforged.neoforge.client.event.InputEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's Minecraft patch: {@code InputEvent.InteractionKeyMappingTriggered} for attacks, uses (per hand) and picks. */
@Mixin(Minecraft.class)
public abstract class MinecraftInputMixin {
    @Shadow public LocalPlayer player;

    private InputEvent.InteractionKeyMappingTriggered neoport$post(int button, InteractionHand hand) {
        Minecraft mc = (Minecraft) (Object) this;
        var key = switch (button) {
            case 0 -> mc.options.keyAttack;
            case 1 -> mc.options.keyUse;
            default -> mc.options.keyPickItem;
        };
        return NeoForge.EVENT_BUS.post(new InputEvent.InteractionKeyMappingTriggered(button, key, hand));
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void neoport$attackKey(CallbackInfoReturnable<Boolean> cir) {
        if (player == null) return;
        var event = neoport$post(0, InteractionHand.MAIN_HAND);
        if (event.isCanceled()) {
            if (event.shouldSwingHand()) player.swing(InteractionHand.MAIN_HAND);
            cir.setReturnValue(false);
        }
    }

    /** Per hand, where vanilla checks the held item: a cancelled event ends the use, as NeoForge's patch returns there. */
    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isItemEnabled(Lnet/minecraft/world/flag/FeatureFlagSet;)Z"))
    private boolean neoport$useKey(ItemStack stack, FeatureFlagSet flags, Operation<Boolean> original, @Local InteractionHand hand) {
        var event = neoport$post(1, hand);
        if (event.isCanceled()) {
            if (event.shouldSwingHand()) player.swing(hand);
            return false;
        }
        return original.call(stack, flags);
    }

    @Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
    private void neoport$pickKey(CallbackInfo ci) {
        if (player != null && neoport$post(2, InteractionHand.MAIN_HAND).isCanceled()) ci.cancel();
    }
}

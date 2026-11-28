package com.otectus.immersivesmithing.mixin.client;

import com.otectus.immersivesmithing.client.work.WorldViewInput;
import com.otectus.immersivesmithing.port.client.InputEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The attack and use keys reach the stations first (Forge's InteractionKeyMappingTriggered on 1.20.1): a canceled attack
 * also stops the held key from mining the station until it is released.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftInteractionMixin {
    @Shadow
    public LocalPlayer player;

    @Unique
    private boolean immersive_smithing$attackHeld;

    @Unique
    private boolean immersive_smithing$fire(InputEvent.InteractionKeyMappingTriggered.Kind kind, InteractionHand hand) {
        InputEvent.InteractionKeyMappingTriggered event = new InputEvent.InteractionKeyMappingTriggered(kind, hand);
        WorldViewInput.onInteraction(event);
        if (!event.isCanceled()) return false;
        if (event.shouldSwingHand() && this.player != null) this.player.swing(hand);
        return true;
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void immersive_smithing$attack(CallbackInfoReturnable<Boolean> cir) {
        if (immersive_smithing$fire(InputEvent.InteractionKeyMappingTriggered.Kind.ATTACK, InteractionHand.MAIN_HAND)) {
            this.immersive_smithing$attackHeld = true;
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void immersive_smithing$keepAttacking(boolean down, CallbackInfo ci) {
        if (!down) this.immersive_smithing$attackHeld = false;
        else if (this.immersive_smithing$attackHeld) ci.cancel();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void immersive_smithing$use(CallbackInfo ci) {
        if (immersive_smithing$fire(InputEvent.InteractionKeyMappingTriggered.Kind.USE_ITEM, InteractionHand.MAIN_HAND)) ci.cancel();
    }
}

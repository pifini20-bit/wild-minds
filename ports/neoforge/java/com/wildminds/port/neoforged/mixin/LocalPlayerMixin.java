package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's LocalPlayer patch: {@code MovementInputUpdateEvent} right after the input is read. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Shadow public ClientInput input;

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = At.Shift.AFTER))
    private void neoport$movementInput(CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new MovementInputUpdateEvent((LocalPlayer) (Object) this, input));
    }
}

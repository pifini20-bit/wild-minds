package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's ServerPlayer patch: the death event, before the player's own death handling. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEventsMixin {
    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void neoport$death(DamageSource source, CallbackInfo ci) {
        if (NeoForge.EVENT_BUS.post(new LivingDeathEvent((ServerPlayer) (Object) this, source)).isCanceled()) ci.cancel();
    }
}

package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wildminds.port.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NeoForge's AbstractClientPlayer patch: {@code ComputeFovModifierEvent} (Tinkers' zoom). */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @WrapOperation(method = "getFieldOfViewModifier", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F"))
    private float neoport$fov(float effectScale, float one, float modifier, Operation<Float> original) {
        ComputeFovModifierEvent event = NeoForge.EVENT_BUS.post(new ComputeFovModifierEvent((AbstractClientPlayer) (Object) this, modifier, effectScale));
        return original.call(effectScale, one, event.getNewFovModifier());
    }
}

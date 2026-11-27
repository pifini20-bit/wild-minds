package com.otectus.immersivesmithing.mixin;

import com.otectus.immersivesmithing.quality.QualityHooks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Smithing quality's mining speed (Forge's PlayerEvent.BreakSpeed on 1.20.1). */
@Mixin(Player.class)
public abstract class PlayerBreakSpeedMixin {
    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void immersive_smithing$quality(BlockState state, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(QualityHooks.breakSpeed((Player) (Object) this, state, cir.getReturnValueF()));
    }
}

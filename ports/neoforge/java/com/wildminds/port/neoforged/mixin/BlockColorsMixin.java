package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.fml.ModLoader;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.minecraft.client.color.block.BlockColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's BlockColors patch: mods add block tint sources once vanilla's are registered. */
@Mixin(BlockColors.class)
public abstract class BlockColorsMixin {
    @Inject(method = "createDefault", at = @At("RETURN"))
    private static void neoport$blockTints(CallbackInfoReturnable<BlockColors> cir) {
        ModLoader.postModEvent(c -> new RegisterColorHandlersEvent.BlockTintSources(cir.getReturnValue()));
    }
}

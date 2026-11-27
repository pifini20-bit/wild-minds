package com.otectus.immersivesmithing.mixin;

import com.otectus.immersivesmithing.port.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the properties made through the port's DeferredRegister the id they are registered under (Immersive Smithing port). */
@Mixin(BlockBehaviour.Properties.class)
public abstract class BlockPropertiesIdMixin {
    @Inject(method = "of", at = @At("RETURN"))
    @SuppressWarnings("unchecked")
    private static void immersive_smithing$id(CallbackInfoReturnable<BlockBehaviour.Properties> cir) {
        ResourceKey<?> key = DeferredRegister.PENDING.get();
        if (key != null && key.isFor(Registries.BLOCK)) cir.getReturnValue().setId((ResourceKey<Block>) key);
    }
}


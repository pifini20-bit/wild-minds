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
@Mixin(Item.Properties.class)
public abstract class ItemPropertiesIdMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    @SuppressWarnings("unchecked")
    private void immersive_smithing$id(CallbackInfo ci) {
        ResourceKey<?> key = DeferredRegister.PENDING.get();
        if (key != null && key.isFor(Registries.ITEM)) ((Item.Properties) (Object) this).setId((ResourceKey<Item>) key);
    }
}


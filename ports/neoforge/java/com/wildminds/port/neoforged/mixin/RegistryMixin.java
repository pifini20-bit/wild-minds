package com.wildminds.port.neoforged.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * NeoForge's Registry patch: a holder is unwrapped to the registry's own (a DeferredHolder to the Reference it stands
 * for) before it is encoded, so mods' DeferredHolders (Tinkers' attributes, effects...) save like vanilla holders.
 */
@Mixin(Registry.class)
public interface RegistryMixin {
    @ModifyVariable(method = "safeCastToReference", at = @At("HEAD"), argsOnly = true)
    private Holder<?> neoport$delegate(Holder<?> holder) {
        return holder.getDelegate();
    }
}

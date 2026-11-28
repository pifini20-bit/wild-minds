package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.common.extensions.SlotExtension;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's Slot#setBackground: the empty slot's sprite, when a mod set one. */
@Mixin(Slot.class)
public abstract class SlotMixin implements SlotExtension {
    @Unique private Identifier neoport$background;

    @Override
    public Slot setBackground(Identifier sprite) {
        this.neoport$background = sprite;
        return (Slot) (Object) this;
    }

    @Inject(method = "getNoItemIcon", at = @At("HEAD"), cancellable = true)
    private void neoport$background(CallbackInfoReturnable<Identifier> cir) {
        if (neoport$background != null) cir.setReturnValue(neoport$background);
    }
}

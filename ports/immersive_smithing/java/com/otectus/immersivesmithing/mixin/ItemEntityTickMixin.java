package com.otectus.immersivesmithing.mixin;

import com.otectus.immersivesmithing.item.HotWorkpieceItem;
import com.otectus.immersivesmithing.item.SmithingTongsItem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A dropped workpiece (or tongs holding one) keeps cooling: Forge's onEntityItemUpdate on 1.20.1. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityTickMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void immersive_smithing$cool(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        ItemStack stack = self.getItem();
        if (stack.getItem() instanceof SmithingTongsItem tongs) tongs.onEntityItemUpdate(stack, self);
        else if (stack.getItem() instanceof HotWorkpieceItem piece) piece.onEntityItemUpdate(stack, self);
    }
}

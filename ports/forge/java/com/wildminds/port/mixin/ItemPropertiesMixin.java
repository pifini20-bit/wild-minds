package com.wildminds.port.mixin;

import com.wildminds.port.forge.registries.PendingIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Item properties take the id of the item being registered when the game reads it (ported Forge mods build properties
 * without one, and often share one object between items).
 */
@Mixin(Item.Properties.class)
public abstract class ItemPropertiesMixin {
    @SuppressWarnings("unchecked")
    private void wildminds$pendingId() {
        ResourceKey<?> key = PendingIds.current();
        if (key != null && key.isFor(Registries.ITEM)) ((Item.Properties) (Object) this).setId((ResourceKey<Item>) key);
    }

    @Inject(method = "itemIdOrThrow", at = @At("HEAD"))
    private void wildminds$id(CallbackInfoReturnable<ResourceKey<Item>> cir) {
        wildminds$pendingId();
    }

    @Inject(method = "effectiveDescriptionId", at = @At("HEAD"))
    private void wildminds$description(CallbackInfoReturnable<String> cir) {
        wildminds$pendingId();
    }

    @Inject(method = "effectiveModel", at = @At("HEAD"))
    private void wildminds$model(CallbackInfoReturnable<net.minecraft.resources.Identifier> cir) {
        wildminds$pendingId();
    }
}

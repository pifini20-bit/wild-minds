package com.wildminds.port.mixin;

import com.wildminds.port.forge.registries.PendingIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Block properties take the id of the block being registered when the game reads it (see ItemPropertiesMixin). */
@Mixin(BlockBehaviour.Properties.class)
public abstract class BlockPropertiesMixin {
    @SuppressWarnings("unchecked")
    private void wildminds$pendingId() {
        ResourceKey<?> key = PendingIds.current();
        if (key != null && key.isFor(Registries.BLOCK)) ((BlockBehaviour.Properties) (Object) this).setId((ResourceKey<Block>) key);
    }

    @Inject(method = "effectiveDescriptionId", at = @At("HEAD"))
    private void wildminds$description(CallbackInfoReturnable<String> cir) {
        wildminds$pendingId();
    }

    @Inject(method = "effectiveDrops", at = @At("HEAD"))
    private void wildminds$drops(CallbackInfoReturnable<Optional<ResourceKey<LootTable>>> cir) {
        wildminds$pendingId();
    }
}

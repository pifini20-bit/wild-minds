package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.common.extensions.IBlockEntityExtension;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's BlockEntity patch: persistent data, saved as "NeoForgeData" next to the block entity's own data. */
@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin implements IBlockEntityExtension {
    @Unique @Nullable private CompoundTag neoport$persistentData;

    @Override
    public CompoundTag getPersistentData() {
        if (neoport$persistentData == null) neoport$persistentData = new CompoundTag();
        return neoport$persistentData;
    }

    @Inject(method = {"saveWithoutMetadata", "saveCustomOnly"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;saveAdditional(Lnet/minecraft/world/level/storage/ValueOutput;)V", shift = At.Shift.AFTER))
    private void neoport$savePersistent(ValueOutput output, CallbackInfo ci) {
        if (neoport$persistentData != null && !neoport$persistentData.isEmpty()) output.store("NeoForgeData", CompoundTag.CODEC, neoport$persistentData);
    }

    @Inject(method = {"loadWithComponents", "loadCustomOnly"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadAdditional(Lnet/minecraft/world/level/storage/ValueInput;)V", shift = At.Shift.AFTER))
    private void neoport$loadPersistent(ValueInput input, CallbackInfo ci) {
        input.read("NeoForgeData", CompoundTag.CODEC).ifPresent(tag -> neoport$persistentData = tag);
    }
}

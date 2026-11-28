package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.common.extensions.IEntityExtension;
import java.util.Collection;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's Entity patch: persistent data (saved as "NeoForgeData"), captured drops and the added-to-level flag. */
@Mixin(Entity.class)
public abstract class EntityMixin implements IEntityExtension {
    @Unique @Nullable private CompoundTag neoport$persistentData;
    @Unique @Nullable private Collection<ItemEntity> neoport$captureDrops;
    @Unique private boolean neoport$addedToLevel;

    @Override
    public CompoundTag getPersistentData() {
        if (neoport$persistentData == null) neoport$persistentData = new CompoundTag();
        return neoport$persistentData;
    }

    @Override
    @Nullable
    public Collection<ItemEntity> captureDrops() {
        return neoport$captureDrops;
    }

    @Override
    @Nullable
    public Collection<ItemEntity> captureDrops(@Nullable Collection<ItemEntity> value) {
        Collection<ItemEntity> old = neoport$captureDrops;
        neoport$captureDrops = value;
        return old;
    }

    @Override
    public boolean isAddedToLevel() {
        return neoport$addedToLevel;
    }

    @Override
    public void onAddedToLevel() {
        neoport$addedToLevel = true;
    }

    @Override
    public void onRemovedFromLevel() {
        neoport$addedToLevel = false;
    }

    @Inject(method = "saveWithoutId", at = @At("TAIL"))
    private void neoport$savePersistent(ValueOutput output, CallbackInfo ci) {
        if (neoport$persistentData != null && !neoport$persistentData.isEmpty()) output.store("NeoForgeData", CompoundTag.CODEC, neoport$persistentData);
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void neoport$loadPersistent(ValueInput input, CallbackInfo ci) {
        input.read("NeoForgeData", CompoundTag.CODEC).ifPresent(tag -> neoport$persistentData = tag);
    }

    /** NeoForge: drops spawned while captured (death loot, shearing) go to the capture list instead of the level. */
    @WrapOperation(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean neoport$captureDrop(ServerLevel level, Entity entity, Operation<Boolean> original) {
        if (neoport$captureDrops != null && entity instanceof ItemEntity item) {
            neoport$captureDrops.add(item);
            return true;
        }
        return original.call(level, entity);
    }
}

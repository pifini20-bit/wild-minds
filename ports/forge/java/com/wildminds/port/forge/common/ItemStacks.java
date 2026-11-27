package com.wildminds.port.forge.common;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;

/**
 * 1.20.1's {@code stack.save(new CompoundTag())} and {@code ItemStack.of(tag)} for ported code: 26.2 encodes stacks with
 * the registries, which the port keeps here (the server's while one runs, else the client's).
 */
public final class ItemStacks {
    public static volatile HolderLookup.Provider registries;

    private static net.minecraft.resources.RegistryOps<net.minecraft.nbt.Tag> ops() {
        HolderLookup.Provider p = registries;
        if (p == null) p = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        return p.createSerializationContext(NbtOps.INSTANCE);
    }

    public static CompoundTag save(ItemStack stack) {
        if (stack.isEmpty()) return new CompoundTag();
        return ItemStack.CODEC.encodeStart(ops(), stack).result().filter(t -> t instanceof CompoundTag).map(t -> (CompoundTag) t)
                .orElseGet(CompoundTag::new);
    }

    public static CompoundTag save(ItemStack stack, CompoundTag into) {
        into.merge(save(stack));
        return into;
    }

    public static ItemStack load(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) return ItemStack.EMPTY;
        return ItemStack.CODEC.parse(ops(), tag).result().orElse(ItemStack.EMPTY);
    }

    private ItemStacks() {}
}

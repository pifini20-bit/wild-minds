package com.otectus.immersivesmithing.port;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * 1.20.1's stack NBT on 26.2 (Immersive Smithing port): the mod's tags live in the stack's custom_data component, read as
 * a copy and written back whole. Also the UUID accessors CompoundTag lost.
 */
public final class Nbt {
    /** The stack's tag (a copy), or null when it has none: 1.20.1's {@code getTag()}. */
    public static CompoundTag tag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || data.isEmpty() ? null : data.copyTag();
    }

    /** The stack's tag (a copy, possibly empty): 1.20.1's {@code getOrCreateTag()} for reading. */
    public static CompoundTag tagOrEmpty(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    public static boolean hasTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && !data.isEmpty();
    }

    /** Changes the stack's tag in place and writes it back (an empty tag removes the component). */
    public static void update(ItemStack stack, Consumer<CompoundTag> change) {
        CompoundTag tag = tagOrEmpty(stack);
        change.accept(tag);
        set(stack, tag);
    }

    public static void set(ItemStack stack, CompoundTag tag) {
        if (tag == null || tag.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** A child compound of the stack's tag (a copy), or null: 1.20.1's {@code getTagElement}. */
    public static CompoundTag element(ItemStack stack, String key) {
        CompoundTag tag = tag(stack);
        return tag == null ? null : tag.getCompound(key).orElse(null);
    }

    /** Changes a child compound of the stack's tag in place (made if missing) and writes it back: 1.20.1's {@code getOrCreateTagElement}. */
    public static void withElement(ItemStack stack, String key, Consumer<CompoundTag> change) {
        update(stack, tag -> {
            CompoundTag element = tag.getCompoundOrEmpty(key);
            change.accept(element);
            tag.put(key, element);
        });
    }

    public static void removeElement(ItemStack stack, String key) {
        if (!hasTag(stack)) return;
        update(stack, tag -> tag.remove(key));
    }

    public static boolean hasUUID(CompoundTag tag, String key) {
        return tag.read(key, UUIDUtil.CODEC).isPresent();
    }

    public static UUID getUUID(CompoundTag tag, String key) {
        return tag.read(key, UUIDUtil.CODEC).orElse(new UUID(0L, 0L));
    }

    public static void putUUID(CompoundTag tag, String key, UUID uuid) {
        tag.store(key, UUIDUtil.CODEC, uuid);
    }

    private Nbt() {}
}

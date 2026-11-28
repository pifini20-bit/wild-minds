package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** NeoForge's DyeColor tags (injected into DyeColor): {@code c:dyes/<color>} and {@code c:dyed/<color>}. */
public interface DyeColorExtension {
    default TagKey<Item> getTag() {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "dyes/" + ((DyeColor) this).getSerializedName()));
    }

    default TagKey<Item> getDyedTag() {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "dyed/" + ((DyeColor) this).getSerializedName()));
    }

    /** NeoForge's static DyeColor#getColor(ItemStack): the stack's dye colour, from its component or its dye tag. */
    @Nullable
    static DyeColor colorOf(ItemStack stack) {
        DyeColor dyeColor = stack.get(DataComponents.DYE);
        if (dyeColor != null) return dyeColor;
        for (DyeColor color : DyeColor.values()) {
            if (stack.is(((DyeColorExtension) (Object) color).getTag())) return color;
        }
        return null;
    }
}

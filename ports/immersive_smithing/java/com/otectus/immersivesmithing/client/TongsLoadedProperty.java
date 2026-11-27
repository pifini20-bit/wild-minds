package com.otectus.immersivesmithing.client;

import com.mojang.serialization.MapCodec;
import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.workpiece.WorkpieceCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Whether tongs hold a workpiece, for their item model ({@code "property": "immersive_smithing:loaded"} in a
 * {@code minecraft:condition} model); 1.20.1's item property "loaded".
 */
public record TongsLoadedProperty() implements ConditionalItemModelProperty {
    public static final MapCodec<TongsLoadedProperty> CODEC = MapCodec.unit(new TongsLoadedProperty());

    public static void register() {
        ConditionalItemModelProperties.ID_MAPPER.put(ImmersiveSmithing.id("loaded"), CODEC);
    }

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed, ItemDisplayContext context) {
        return WorkpieceCodec.isHolding(stack);
    }

    @Override
    public MapCodec<TongsLoadedProperty> type() {
        return CODEC;
    }
}

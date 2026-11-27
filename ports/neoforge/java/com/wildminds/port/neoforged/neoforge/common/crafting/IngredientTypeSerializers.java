package com.wildminds.port.neoforged.neoforge.common.crafting;

import com.mojang.serialization.MapCodec;
import com.wildminds.port.neoforged.neoforge.registries.NeoForgeRegistries;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * Bridges NeoForge's ingredient types to Fabric's custom ingredient serializers: each type registered in
 * {@link NeoForgeRegistries#INGREDIENT_TYPES} gets a Fabric serializer under the same id, so ingredients written
 * {@code {"fabric:type": "<id>", ...}} (the build renames NeoForge's {@code neoforge:ingredient_type} key) decode
 * through Fabric's ingredient codec.
 */
public final class IngredientTypeSerializers {
    private static final Map<IngredientType<?>, CustomIngredientSerializer<?>> SERIALIZERS = new ConcurrentHashMap<>();

    /** Listens for ingredient type registrations; the port's bootstrap calls this before any mod registers. */
    public static void init() {
        RegistryEntryAddedCallback.event(NeoForgeRegistries.INGREDIENT_TYPES).register((rawId, id, type) -> register(id, type));
        NeoForgeRegistries.INGREDIENT_TYPES.entrySet().forEach(e -> register(e.getKey().identifier(), e.getValue()));
    }

    private static void register(Identifier id, IngredientType<?> type) {
        SERIALIZERS.computeIfAbsent(type, t -> {
            CustomIngredientSerializer<?> serializer = new TypeSerializer<>(id, t);
            CustomIngredientSerializer.register(serializer);
            return serializer;
        });
    }

    static CustomIngredientSerializer<?> of(IngredientType<?> type) {
        CustomIngredientSerializer<?> serializer = SERIALIZERS.get(type);
        if (serializer == null) {
            Identifier id = NeoForgeRegistries.INGREDIENT_TYPES.getKey(type);
            if (id == null) throw new IllegalStateException("Ingredient type is not registered: " + type);
            register(id, type);
            serializer = SERIALIZERS.get(type);
        }
        return serializer;
    }

    @SuppressWarnings("unchecked")
    private record TypeSerializer<T extends ICustomIngredient>(Identifier id, IngredientType<T> type) implements CustomIngredientSerializer<CustomIngredient> {
        @Override
        public Identifier getIdentifier() {
            return id;
        }

        @Override
        public MapCodec<CustomIngredient> getCodec() {
            return (MapCodec<CustomIngredient>) (MapCodec<?>) type.codec();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CustomIngredient> getStreamCodec() {
            return (StreamCodec<RegistryFriendlyByteBuf, CustomIngredient>) (StreamCodec<?, ?>) type.streamCodec();
        }
    }

    private IngredientTypeSerializers() {}
}

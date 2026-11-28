package com.wildminds.port.neoforged.neoforge.common.world;

import com.mojang.serialization.MapCodec;
import com.wildminds.port.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

/**
 * NeoForge's {@code neoforge:none} biome and structure modifiers (data packs use them to switch a modifier off). The
 * port registers only these; the world modifiers themselves are not applied yet.
 */
public final class NoneModifiers {
    public static final BiomeModifier NONE_BIOME = new BiomeModifier() {
        @Override
        public MapCodec<? extends BiomeModifier> codec() {
            return NONE_BIOME_CODEC;
        }
    };
    public static final StructureModifier NONE_STRUCTURE = new StructureModifier() {
        @Override
        public MapCodec<? extends StructureModifier> codec() {
            return NONE_STRUCTURE_CODEC;
        }
    };
    static final MapCodec<BiomeModifier> NONE_BIOME_CODEC = MapCodec.unit(() -> NONE_BIOME);
    static final MapCodec<StructureModifier> NONE_STRUCTURE_CODEC = MapCodec.unit(() -> NONE_STRUCTURE);

    public static void register() {
        Identifier none = Identifier.fromNamespaceAndPath("neoforge", "none");
        Registry.register(NeoForgeRegistries.BIOME_MODIFIER_SERIALIZERS, none, NONE_BIOME_CODEC);
        Registry.register(NeoForgeRegistries.STRUCTURE_MODIFIER_SERIALIZERS, none, NONE_STRUCTURE_CODEC);
    }

    private NoneModifiers() {}
}

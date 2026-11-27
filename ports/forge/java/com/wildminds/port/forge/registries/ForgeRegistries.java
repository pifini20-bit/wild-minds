package com.wildminds.port.forge.registries;

import com.wildminds.port.forge.fluids.FluidType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/** Forge's ForgeRegistries: the vanilla registries, plus Forge's own ones as {@link SimpleForgeRegistry}. */
public final class ForgeRegistries {
    public static final IForgeRegistry<net.minecraft.world.level.block.Block> BLOCKS = new VanillaForgeRegistry<>(BuiltInRegistries.BLOCK);
    public static final IForgeRegistry<net.minecraft.world.level.material.Fluid> FLUIDS = new VanillaForgeRegistry<>(BuiltInRegistries.FLUID);
    public static final IForgeRegistry<net.minecraft.world.item.Item> ITEMS = new VanillaForgeRegistry<>(BuiltInRegistries.ITEM);
    public static final IForgeRegistry<net.minecraft.world.effect.MobEffect> MOB_EFFECTS = new VanillaForgeRegistry<>(BuiltInRegistries.MOB_EFFECT);
    public static final IForgeRegistry<net.minecraft.sounds.SoundEvent> SOUND_EVENTS = new VanillaForgeRegistry<>(BuiltInRegistries.SOUND_EVENT);
    public static final IForgeRegistry<net.minecraft.world.item.alchemy.Potion> POTIONS = new VanillaForgeRegistry<>(BuiltInRegistries.POTION);
    public static final IForgeRegistry<net.minecraft.world.entity.EntityType<?>> ENTITY_TYPES = new VanillaForgeRegistry<>(BuiltInRegistries.ENTITY_TYPE);
    public static final IForgeRegistry<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITY_TYPES = new VanillaForgeRegistry<>(BuiltInRegistries.BLOCK_ENTITY_TYPE);
    public static final IForgeRegistry<net.minecraft.core.particles.ParticleType<?>> PARTICLE_TYPES = new VanillaForgeRegistry<>(BuiltInRegistries.PARTICLE_TYPE);
    public static final IForgeRegistry<net.minecraft.world.inventory.MenuType<?>> MENU_TYPES = new VanillaForgeRegistry<>(BuiltInRegistries.MENU);
    public static final IForgeRegistry<net.minecraft.world.item.crafting.RecipeType<?>> RECIPE_TYPES = new VanillaForgeRegistry<>(BuiltInRegistries.RECIPE_TYPE);
    public static final IForgeRegistry<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPE_SERIALIZERS = new VanillaForgeRegistry<>(BuiltInRegistries.RECIPE_SERIALIZER);
    public static final IForgeRegistry<net.minecraft.world.entity.ai.attributes.Attribute> ATTRIBUTES = new VanillaForgeRegistry<>(BuiltInRegistries.ATTRIBUTE);
    public static final IForgeRegistry<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES = new VanillaForgeRegistry<>(BuiltInRegistries.FEATURE);
    public static final IForgeRegistry<net.minecraft.commands.synchronization.ArgumentTypeInfo<?, ?>> COMMAND_ARGUMENT_TYPES = new VanillaForgeRegistry<>(BuiltInRegistries.COMMAND_ARGUMENT_TYPE);
    public static final IForgeRegistry<net.minecraft.world.entity.schedule.Activity> ACTIVITIES = new VanillaForgeRegistry<>(BuiltInRegistries.ACTIVITY);
    public static final IForgeRegistry<net.minecraft.world.level.block.state.properties.BlockSetType> BLOCK_SET_TYPES = null;

    public static final IForgeRegistry<FluidType> FLUID_TYPES = new SimpleForgeRegistry<>(Keys.FLUID_TYPES);
    public static final IForgeRegistry<net.minecraft.world.item.ItemDisplayContext> DISPLAY_CONTEXTS = displayContexts();

    private static IForgeRegistry<net.minecraft.world.item.ItemDisplayContext> displayContexts() {
        SimpleForgeRegistry<net.minecraft.world.item.ItemDisplayContext> r = new SimpleForgeRegistry<>(Keys.DISPLAY_CONTEXTS);
        for (var c : net.minecraft.world.item.ItemDisplayContext.values()) r.register(Identifier.withDefaultNamespace(c.getSerializedName()), c);
        return r;
    }

    public static final class Keys {
        public static final ResourceKey<Registry<net.minecraft.world.level.block.Block>> BLOCKS = Registries.BLOCK;
        public static final ResourceKey<Registry<net.minecraft.world.item.Item>> ITEMS = Registries.ITEM;
        public static final ResourceKey<Registry<net.minecraft.world.level.material.Fluid>> FLUIDS = Registries.FLUID;
        public static final ResourceKey<Registry<net.minecraft.world.level.biome.Biome>> BIOMES = Registries.BIOME;
        public static final ResourceKey<Registry<net.minecraft.world.level.biome.Biome>> BIOME = Registries.BIOME;
        public static final ResourceKey<Registry<net.minecraft.world.entity.EntityType<?>>> ENTITY_TYPES = Registries.ENTITY_TYPE;
        public static final ResourceKey<Registry<net.minecraft.world.level.block.entity.BlockEntityType<?>>> BLOCK_ENTITY_TYPES = Registries.BLOCK_ENTITY_TYPE;
        public static final ResourceKey<Registry<net.minecraft.world.effect.MobEffect>> MOB_EFFECTS = Registries.MOB_EFFECT;
        public static final ResourceKey<Registry<net.minecraft.world.item.crafting.RecipeSerializer<?>>> RECIPE_SERIALIZERS = Registries.RECIPE_SERIALIZER;
        public static final ResourceKey<Registry<net.minecraft.world.item.crafting.RecipeType<?>>> RECIPE_TYPES = Registries.RECIPE_TYPE;
        public static final ResourceKey<Registry<FluidType>> FLUID_TYPES = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("forge", "fluid_type"));
        public static final ResourceKey<Registry<net.minecraft.world.item.ItemDisplayContext>> DISPLAY_CONTEXTS = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("forge", "display_contexts"));
        public static final ResourceKey<Registry<com.mojang.serialization.Codec<? extends com.wildminds.port.forge.common.loot.IGlobalLootModifier>>> GLOBAL_LOOT_MODIFIER_SERIALIZERS = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("forge", "global_loot_modifier_serializers"));

        private Keys() {}
    }

    /** The Forge view of a registry key: vanilla when the game has it, else Forge's own. */
    @SuppressWarnings("unchecked")
    public static <V> IForgeRegistry<V> byKey(ResourceKey<? extends Registry<V>> key) {
        if (key.equals(Keys.FLUID_TYPES)) return (IForgeRegistry<V>) FLUID_TYPES;
        if (key.equals(Keys.DISPLAY_CONTEXTS)) return (IForgeRegistry<V>) DISPLAY_CONTEXTS;
        Registry<V> vanilla = (Registry<V>) BuiltInRegistries.REGISTRY.getValue(key.identifier());
        if (vanilla != null) return new VanillaForgeRegistry<>(vanilla);
        return (IForgeRegistry<V>) EXTRA.computeIfAbsent(key.identifier(), id -> new SimpleForgeRegistry<>((ResourceKey<Registry<Object>>) (Object) key));
    }

    private static final java.util.Map<Identifier, IForgeRegistry<?>> EXTRA = new java.util.concurrent.ConcurrentHashMap<>();

    private ForgeRegistries() {}
}

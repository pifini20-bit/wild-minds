/*
 * Copyright (c) Forge Development LLC and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.common;

import com.google.common.base.CaseFormat;
import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.google.common.graph.Graph;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Lifecycle;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.IdentifierException;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ChatDecorator;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.SyncedDataHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.stats.RecipeBookSettings;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.CrudeIncrementalIntIdentityHashBiMap;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.fixes.StructuresBecomeConfiguredFix;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TippedArrowItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.WorldData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.wildminds.port.neoforged.fml.ModList;
import com.wildminds.port.neoforged.fml.ModLoader;
import com.wildminds.port.neoforged.fml.i18n.MavenVersionTranslator;
import com.wildminds.port.neoforged.fml.loading.toposort.CyclePresentException;
import com.wildminds.port.neoforged.fml.loading.toposort.TopologicalSort;
import com.wildminds.port.neoforged.neoforge.common.conditions.ConditionalOps;
import com.wildminds.port.neoforged.neoforge.common.config.NeoForgeServerConfig;
import com.wildminds.port.neoforged.neoforge.common.damagesource.DamageContainer;
import com.wildminds.port.neoforged.neoforge.common.extensions.IBlockExtension;
import com.wildminds.port.neoforged.neoforge.common.extensions.IEntityExtension;
import com.wildminds.port.neoforged.neoforge.common.loot.IGlobalLootModifier;
import com.wildminds.port.neoforged.neoforge.common.loot.LootModifierManager;
import com.wildminds.port.neoforged.neoforge.common.loot.LootTableIdCondition;
import com.wildminds.port.neoforged.neoforge.common.util.BlockSnapshot;
import com.wildminds.port.neoforged.neoforge.common.util.Lazy;
import com.wildminds.port.neoforged.neoforge.event.AnvilUpdateEvent;
import com.wildminds.port.neoforged.neoforge.event.DifficultyChangeEvent;
import com.wildminds.port.neoforged.neoforge.event.EventHooks;
import com.wildminds.port.neoforged.neoforge.event.GrindstoneEvent;
import com.wildminds.port.neoforged.neoforge.event.ItemAttributeModifierEvent;
import com.wildminds.port.neoforged.neoforge.event.ItemStackedOnOtherEvent;
import com.wildminds.port.neoforged.neoforge.event.ModMismatchEvent;
import com.wildminds.port.neoforged.neoforge.event.RegisterStructureConversionsEvent;
import com.wildminds.port.neoforged.neoforge.event.ServerChatEvent;
import com.wildminds.port.neoforged.neoforge.event.VanillaGameEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.item.ItemTossEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.EnderManAngerEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDrownEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingFallEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.MobEffectEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.AnvilCraftEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.CustomClickActionEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import com.wildminds.port.neoforged.neoforge.event.level.BlockDropsEvent;
import com.wildminds.port.neoforged.neoforge.event.level.BlockEvent;
import com.wildminds.port.neoforged.neoforge.event.level.NoteBlockEvent;
import com.wildminds.port.neoforged.neoforge.event.level.block.BreakBlockEvent;
import com.wildminds.port.neoforged.neoforge.event.level.block.CropGrowEvent;
import com.wildminds.port.neoforged.neoforge.fluids.FluidType;
import com.wildminds.port.neoforged.neoforge.internal.NeoForgeProxy;
import com.wildminds.port.neoforged.neoforge.network.PacketDistributor;
import com.wildminds.port.neoforged.neoforge.network.payload.RecipeContentPayload;
import com.wildminds.port.neoforged.neoforge.registries.NeoForgeRegistries;
import com.wildminds.port.neoforged.neoforge.resource.NeoForgeReloadListeners;
import com.wildminds.port.neoforged.neoforge.resource.ResourcePackLoader;
import com.wildminds.port.neoforged.neoforge.server.ServerLifecycleHooks;
import com.wildminds.port.neoforged.neoforge.server.permission.PermissionAPI;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

/**
 * Class for various common (i.e. client and server-side) hooks.
 */
public class CommonHooks {

    private static final Logger LOGGER = LogManager.getLogger();

    @Nullable
    public static ItemEntity onPlayerTossEvent(Player player, ItemStack item, boolean dropAround, boolean includeName) {
        player.captureDrops(Lists.newArrayList());
        ItemEntity ret = player.drop(item, dropAround, includeName);
        player.captureDrops(null);

        if (ret == null)
            return null;

        ItemTossEvent event = new ItemTossEvent(ret, player);
        if (NeoForge.EVENT_BUS.post(event).isCanceled())
            return null;

        if (!player.level().isClientSide())
            player.level().addFreshEntity(event.getEntity());
        return event.getEntity();
    }

    /**
     * Fires {@link BlockEvent.BreakEvent}, pre-emptively canceling the event based on the conditions that will cause the block to not be broken anyway.
     * <p>
     * Note that undoing the pre-cancel will not permit breaking the block, since the vanilla conditions will always be checked.
     *
     * @param level    The level
     * @param gameType The game type of the breaking player
     * @param player   The breaking player
     * @param pos      The position of the block being broken
     * @param state    The state of the block being broken
     * @return The event
     */
    public static BreakBlockEvent fireBlockBreak(Level level, GameType gameType, Player player, BlockPos pos, BlockState state) {
        boolean preCancelEvent = false;

        ItemStack itemstack = player.getMainHandItem();
        if (!itemstack.isEmpty() && !itemstack.canDestroyBlock(state, level, pos, player)) {
            preCancelEvent = true;
        }

        if (player.blockActionRestricted(level, pos, gameType)) {
            preCancelEvent = true;
        }

        if (state.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks()) {
            preCancelEvent = true;
        }

        var event = new BreakBlockEvent(level, pos, state, player);
        event.setCanceled(preCancelEvent);
        NeoForge.EVENT_BUS.post(event);

        // If the event is canceled on the server, let the client know the block still exists
        if (event.isCanceled() && event.shouldNotifyClient() && player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundBlockUpdatePacket(pos, state));
        }

        return event;
    }

    private static final ThreadLocal<@Nullable Player> craftingPlayer = new ThreadLocal<>();

    public static void setCraftingPlayer(@Nullable Player player) {
        craftingPlayer.set(player);
    }

    @Nullable
    public static Player getCraftingPlayer() {
        return craftingPlayer.get();
    }

    /**
     * Fires the {@link CriticalHitEvent} and returns the resulting event.
     *
     * @param player          The attacking player
     * @param target          The attack target
     * @param vanillaCritical If the attack would have been a critical hit by vanilla's rules in {@link Player#attack(Entity)}.
     * @param damageModifier  The base damage modifier. Vanilla critical hits have a damage modifier of 1.5.
     */
    public static CriticalHitEvent fireCriticalHit(Player player, Entity target, boolean vanillaCritical, float damageModifier) {
        return NeoForge.EVENT_BUS.post(new CriticalHitEvent(player, target, damageModifier, vanillaCritical));
    }

    /**
     * Hook to fire {@link ItemAttributeModifierEvent}. Modders should use {@link ItemStack#forEachModifier(EquipmentSlot, BiConsumer)} instead.
     */
    public static ItemAttributeModifiers computeModifiedAttributes(ItemStack stack, ItemAttributeModifiers defaultModifiers) {
        ItemAttributeModifierEvent event = new ItemAttributeModifierEvent(stack, defaultModifiers);
        NeoForge.EVENT_BUS.post(event);
        return event.build();
    }

    /**
     * Hook to fire {@link LivingGetProjectileEvent}. Returns the ammo to be used.
     */
    public static ItemStack getProjectile(LivingEntity entity, ItemStack projectileWeaponItem, ItemStack projectile) {
        LivingGetProjectileEvent event = new LivingGetProjectileEvent(entity, projectileWeaponItem, projectile);
        NeoForge.EVENT_BUS.post(event);
        return event.getProjectileItemStack();
    }

    /**
     * Used as the default implementation of {@link Item#getCreatorModId}. Call that method instead.
     */
    @Nullable
    public static String getDefaultCreatorModId(HolderLookup.Provider registries, ItemStack itemStack) {
        Item item = itemStack.getItem();
        Identifier registryName = BuiltInRegistries.ITEM.getKey(item);
        String modId = registryName == null ? null : registryName.getNamespace();
        if ("minecraft".equals(modId)) {
            if (itemStack.has(DataComponents.STORED_ENCHANTMENTS)) {
                Set<Holder<Enchantment>> enchantments = itemStack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet();
                if (enchantments.size() == 1) {
                    Holder<Enchantment> enchantmentHolder = enchantments.iterator().next();
                    Optional<ResourceKey<Enchantment>> key = enchantmentHolder.unwrapKey();
                    if (key.isPresent()) {
                        return key.get().identifier().getNamespace();
                    }
                }
            } else if (item instanceof PotionItem || item instanceof TippedArrowItem) {
                PotionContents potionContents = itemStack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
                Optional<Holder<Potion>> potionType = potionContents.potion();
                Optional<ResourceKey<Potion>> key = potionType.flatMap(Holder::unwrapKey);
                if (key.isPresent()) {
                    return key.get().identifier().getNamespace();
                }
            } else if (item instanceof SpawnEggItem spawnEggItem) {
                Optional<ResourceKey<EntityType<?>>> key = BuiltInRegistries.ENTITY_TYPE.getResourceKey(spawnEggItem.getType(itemStack));
                if (key.isPresent()) {
                    return key.get().identifier().getNamespace();
                }
            }
        }
        return modId;
    }

    @Nullable
    private static ListTag modList;

    /**
     * Marks a class as being safe to use as a {@link DataComponents data component}.
     * Keep in mind that data components are compared with {@link Object#equals(Object)}
     * and hashed with {@link Object#hashCode()}.
     * <b>They must also be immutable.</b>
     *
     * <p>Only call this method if the default implementations of {@link Object#equals(Object)}
     * and {@link Object#hashCode()} are suitable for this class,
     * and if instances of this class are immutable.
     * Typically, this is only the case for singletons such as {@link Block} instances.
     */
    public static void markComponentClassAsValid(Class<?> clazz) {
        if (clazz.isRecord() || clazz.isEnum()) {
            throw new IllegalArgumentException("Records and enums are always valid components");
        }

        if (overridesEqualsAndHashCode(clazz)) {
            throw new IllegalArgumentException("Class " + clazz + " already overrides equals and hashCode");
        }

        checkedComponentClasses.add(clazz);
    }

    static {
        // Block, Fluid, Item, etc. are handled via the registry check further down

        // Mark common interned classes as valid
        markComponentClassAsValid(ResourceKey.class);
        markComponentClassAsValid(HolderSet.Named.class);
    }

    /// Toposort the given graph, throwing a descriptive exception if the graph contains cycles.
    ///
    /// @param graph           The graph to sort
    /// @param values          The values of the graph in insertion order for secondary ordering
    /// @param typeDescription A descriptive name of the type being sorted
    /// @param valuePrinter    A function converting the sorted values to a human-readable representation
    /// @return the sorted list of values
    public static <T> List<T> sortGraphChecked(Graph<T> graph, Collection<T> values, String typeDescription, Function<T, ?> valuePrinter) {
        // Build the index mapping in a way that can be used as a comparator to preserve insertion order.
        Object2IntMap<T> insertionOrder = new Object2IntOpenHashMap<>();
        int idx = 0;
        for (T value : values) {
            insertionOrder.put(value, idx++);
        }

        // Do the sort.
        try {
            return TopologicalSort.topologicalSort(graph, Comparator.comparingInt(insertionOrder::getInt));
        } catch (CyclePresentException ex) {
            // Build a real error message and re-throw.
            StringBuilder sb = new StringBuilder();
            sb.append("Cycles were detected during ").append(typeDescription).append(" sorting:\n");

            Set<Set<T>> cycles = ex.getCycles();
            idx = 0;
            for (Set<T> cycle : cycles) {
                sb.append(idx++).append(": ");
                for (T key : cycle) {
                    sb.append(valuePrinter.apply(key)).append("->");
                }
                sb.append(valuePrinter.apply(cycle.iterator().next())).append('\n');
            }

            throw new IllegalArgumentException(sb.toString());
        }
    }
}

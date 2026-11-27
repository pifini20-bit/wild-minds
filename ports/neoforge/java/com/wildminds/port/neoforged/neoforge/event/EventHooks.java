/*
 * Copyright (c) Forge Development LLC and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.DynamicOps;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stat;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Player.BedSleepingProblem;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.AlterGroundDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.wildminds.port.neoforged.fml.ModLoader;
import com.wildminds.port.neoforged.fml.loading.FMLEnvironment;
import com.wildminds.port.neoforged.neoforge.common.ItemAbility;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.common.extensions.IFluidStateExtension;
import com.wildminds.port.neoforged.neoforge.common.extensions.IOwnedSpawner;
import com.wildminds.port.neoforged.neoforge.common.util.BlockSnapshot;
import com.wildminds.port.neoforged.neoforge.common.util.ClockAdjustment;
import com.wildminds.port.neoforged.neoforge.common.util.InsertableLinkedOpenCustomHashSet;
import com.wildminds.port.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent;
import com.wildminds.port.neoforged.neoforge.event.brewing.PotionBrewEvent;
import com.wildminds.port.neoforged.neoforge.event.enchanting.EnchantedBlockLootEvent;
import com.wildminds.port.neoforged.neoforge.event.enchanting.EnchantedEntityLootEvent;
import com.wildminds.port.neoforged.neoforge.event.enchanting.EnchantmentLevelSetEvent;
import com.wildminds.port.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityMountEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityTeleportEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingHealEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.MobEffectEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck;
import com.wildminds.port.neoforged.neoforge.event.entity.living.MobSpawnEvent.SpawnPlacementCheck;
import com.wildminds.port.neoforged.neoforge.event.entity.living.MobSplitEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.SpawnClusterSizeEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementProgressEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementProgressEvent.ProgressType;
import com.wildminds.port.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.ArrowNockEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.BonemealEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.FluidTooltipEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PermissionsChangedEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import com.wildminds.port.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent;
import com.wildminds.port.neoforged.neoforge.event.level.AlterGroundEvent;
import com.wildminds.port.neoforged.neoforge.event.level.AlterGroundEvent.StateProvider;
import com.wildminds.port.neoforged.neoforge.event.level.BlockEvent;
import com.wildminds.port.neoforged.neoforge.event.level.BlockEvent.BlockToolModificationEvent;
import com.wildminds.port.neoforged.neoforge.event.level.BlockEvent.EntityMultiPlaceEvent;
import com.wildminds.port.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;
import com.wildminds.port.neoforged.neoforge.event.level.BlockEvent.NeighborNotifyEvent;
import com.wildminds.port.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import com.wildminds.port.neoforged.neoforge.event.level.ChunkTicketLevelUpdatedEvent;
import com.wildminds.port.neoforged.neoforge.event.level.ChunkWatchEvent;
import com.wildminds.port.neoforged.neoforge.event.level.ExplosionEvent;
import com.wildminds.port.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import com.wildminds.port.neoforged.neoforge.event.level.GameRuleChangedEvent;
import com.wildminds.port.neoforged.neoforge.event.level.LevelEvent;
import com.wildminds.port.neoforged.neoforge.event.level.ModifyCustomSpawnersEvent;
import com.wildminds.port.neoforged.neoforge.event.level.PistonEvent;
import com.wildminds.port.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import com.wildminds.port.neoforged.neoforge.event.level.block.CreateFluidSourceEvent;
import com.wildminds.port.neoforged.neoforge.event.tick.EntityTickEvent;
import com.wildminds.port.neoforged.neoforge.event.tick.LevelTickEvent;
import com.wildminds.port.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.wildminds.port.neoforged.neoforge.event.tick.ServerTickEvent;
import com.wildminds.port.neoforged.neoforge.fluids.FluidStack;
import com.wildminds.port.neoforged.neoforge.resource.ListenerKey;
import com.wildminds.port.neoforged.neoforge.resource.ReloadListenerSort;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

public class EventHooks {
    public static boolean onMultiBlockPlace(@Nullable Entity entity, List<BlockSnapshot> blockSnapshots, Direction direction) {
        BlockSnapshot snap = blockSnapshots.get(0);
        BlockState placedAgainst = snap.getLevel().getBlockState(snap.getPos().relative(direction.getOpposite()));
        EntityMultiPlaceEvent event = new EntityMultiPlaceEvent(blockSnapshots, placedAgainst, entity);
        return NeoForge.EVENT_BUS.post(event).isCanceled();
    }

    public static boolean onBlockPlace(@Nullable Entity entity, BlockSnapshot blockSnapshot, Direction direction) {
        BlockState placedAgainst = blockSnapshot.getLevel().getBlockState(blockSnapshot.getPos().relative(direction.getOpposite()));
        EntityPlaceEvent event = new BlockEvent.EntityPlaceEvent(blockSnapshot, placedAgainst, entity);
        return NeoForge.EVENT_BUS.post(event).isCanceled();
    }

    public static boolean doPlayerHarvestCheck(Player player, BlockState state, BlockGetter level, BlockPos pos) {
        // Call deprecated hasCorrectToolForDrops overload for a fallback value, in turn the non-deprecated overload calls this method
        boolean vanillaValue = player.hasCorrectToolForDrops(state);
        PlayerEvent.HarvestCheck event = NeoForge.EVENT_BUS.post(new PlayerEvent.HarvestCheck(player, state, level, pos, vanillaValue));
        return event.canHarvest();
    }

    public static void onPlayerDestroyItem(Player player, ItemStack stack, @Nullable InteractionHand hand) {
        NeoForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, stack, hand));
    }

    /**
     * Finalizes the spawn of a mob by firing the {@link FinalizeSpawnEvent} and calling {@link Mob#finalizeSpawn} with the result.
     * <p>
     * Mods should call this method in place of calling {@link Mob#finalizeSpawn}, unless calling super from within an override.
     * Vanilla calls to {@link Mob#finalizeSpawn} are replaced with calls to this method via coremod, so calls to this method will not show in an IDE.
     * <p>
     * When interfacing with this event, write all code as normal, and replace the call to {@link Mob#finalizeSpawn} with a call to this method.<p>
     * As an example, the following code block:
     * <code>
     * 
     * <pre>
     * var zombie = new Zombie(level);
     * zombie.finalizeSpawn(level, difficulty, spawnType, spawnData);
     * level.tryAddFreshEntityWithPassengers(zombie);
     * if (zombie.isAddedToLevel()) {
     *     // Do stuff with your new zombie
     * }
     * </pre>
     * 
     * </code>
     * Would become:
     * <code>
     * 
     * <pre>
     * var zombie = new Zombie(level);
     * EventHooks.finalizeMobSpawn(zombie, level, difficulty, spawnType, spawnData);
     * level.tryAddFreshEntityWithPassengers(zombie);
     * if (zombie.isAddedToLevel()) {
     *     // Do stuff with your new zombie
     * }
     * </pre>
     * 
     * </code>
     * The only code that changes is the {@link Mob#finalizeSpawn} call.
     * 
     * @param mob        The mob whose spawn is being finalized
     * @param level      The level the mob will be spawned in
     * @param difficulty The local difficulty at the position of the mob
     * @param spawnType  The type of spawn that is occuring
     * @param spawnData  Optional spawn data relevant to the mob being spawned
     * @return The SpawnGroupData from the finalize, or null if it was canceled. The return value of this method has no bearing on if the entity will be spawned
     * 
     * @see FinalizeSpawnEvent
     * @see Mob#finalizeSpawn(ServerLevelAccessor, DifficultyInstance, EntitySpawnReason, SpawnGroupData)
     * 
     * @apiNote Callers do not need to check if the entity's spawn was cancelled, as the spawn will be blocked by Forge.
     * 
     * @implNote Changes to the signature of this method must be reflected in the method redirector coremod.
     */
    @Nullable
    @SuppressWarnings("deprecation") // Call to deprecated Mob#finalizeSpawn is expected.
    public static SpawnGroupData finalizeMobSpawn(Mob mob, ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnType, @Nullable SpawnGroupData spawnData) {
        var event = new FinalizeSpawnEvent(mob, level, mob.getX(), mob.getY(), mob.getZ(), difficulty, spawnType, spawnData, null);
        NeoForge.EVENT_BUS.post(event);

        if (!event.isCanceled()) {
            return mob.finalizeSpawn(level, event.getDifficulty(), event.getSpawnType(), event.getSpawnData());
        }

        return null;
    }

    public static int getItemBurnTime(ItemStack itemStack, int burnTime, @Nullable RecipeType<?> recipeType, FuelValues fuelValues) {
        FurnaceFuelBurnTimeEvent event = new FurnaceFuelBurnTimeEvent(itemStack, burnTime, recipeType, fuelValues);
        NeoForge.EVENT_BUS.post(event);
        return event.getBurnTime();
    }

    public static FluidTooltipEvent onFluidTooltip(FluidStack fluidStack, @Nullable Player entityPlayer, List<Component> list, TooltipFlag flags, Item.TooltipContext context) {
        FluidTooltipEvent event = new FluidTooltipEvent(fluidStack, entityPlayer, list, flags, context);
        NeoForge.EVENT_BUS.post(event);
        return event;
    }

    @Nullable
    public static BlockState onToolUse(BlockState originalState, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
        BlockToolModificationEvent event = new BlockToolModificationEvent(originalState, context, itemAbility, simulate);
        return NeoForge.EVENT_BUS.post(event).isCanceled() ? null : event.getFinalState();
    }

    public static boolean canMountEntity(Entity entityMounting, Entity entityBeingMounted, boolean isMounting) {
        boolean isCanceled = NeoForge.EVENT_BUS.post(new EntityMountEvent(entityMounting, entityBeingMounted, entityMounting.level(), isMounting)).isCanceled();

        if (isCanceled) {
            entityMounting.absSnapTo(entityMounting.getX(), entityMounting.getY(), entityMounting.getZ(), entityMounting.yRotO, entityMounting.xRotO);
            return false;
        } else
            return true;
    }

    public static InteractionResult onArrowNock(ItemStack item, Level level, Player player, InteractionHand hand, boolean hasAmmo) {
        ArrowNockEvent event = new ArrowNockEvent(player, item, hand, level, hasAmmo);
        if (NeoForge.EVENT_BUS.post(event).isCanceled())
            return InteractionResult.FAIL;
        return event.getAction();
    }

    public static int onArrowLoose(ItemStack stack, Level level, Player player, int charge, boolean hasAmmo) {
        ArrowLooseEvent event = new ArrowLooseEvent(player, stack, level, charge, hasAmmo);
        if (NeoForge.EVENT_BUS.post(event).isCanceled())
            return -1;
        return event.getCharge();
    }

    public static boolean onProjectileImpact(Projectile projectile, HitResult ray) {
        return NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(projectile, ray)).isCanceled();
    }

    public static boolean onEntityDestroyBlock(LivingEntity entity, BlockPos pos, BlockState state) {
        return !NeoForge.EVENT_BUS.post(new LivingDestroyBlockEvent(entity, pos, state)).isCanceled();
    }

    /**
     * Checks if an entity can perform a griefing action.
     * <p>
     * If an entity is provided, this method fires {@link EntityMobGriefingEvent}.
     * If an entity is not provided, this method returns the value of {@link GameRules#MOB_GRIEFING}.
     * 
     * @param level  The level of the action
     * @param entity The entity performing the action, or null if unknown.
     * @return
     */
    public static boolean canEntityGrief(ServerLevel level, @Nullable Entity entity) {
        if (entity == null)
            return level.getGameRules().get(GameRules.MOB_GRIEFING);

        return NeoForge.EVENT_BUS.post(new EntityMobGriefingEvent(level, entity)).canGrief();
    }

    public static void firePlayerCraftingEvent(Player player, ItemStack crafted, Container craftMatrix) {
        NeoForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(player, crafted, craftMatrix));
    }

    /**
     * Fires {@link GetEnchantmentLevelEvent} and for a single enchantment, returning the (possibly event-modified) level.
     * 
     * @param level The original level of the enchantment as provided by the Item.
     * @param stack The stack being queried against.
     * @param ench  The enchantment being queried for.
     * @return The new level of the enchantment.
     */
    public static int getEnchantmentLevelSpecific(int level, ItemInstance stack, Holder<Enchantment> ench) {
        RegistryLookup<Enchantment> lookup = ench.unwrapLookup();
        if (lookup == null) { // Pretty sure this is never null, but I can't *prove* that it isn't.
            return level;
        }

        var enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.set(ench, level);
        var event = new GetEnchantmentLevelEvent(stack, enchantments, ench, ench.unwrapLookup());
        NeoForge.EVENT_BUS.post(event);
        return enchantments.getLevel(ench);
    }

    /**
     * Fires {@link GetEnchantmentLevelEvent} and for all enchantments, returning the (possibly event-modified) enchantment map.
     * 
     * @param enchantments The original enchantment map as provided by the Item.
     * @param stack        The stack being queried against.
     * @return The new enchantment map.
     */
    public static ItemEnchantments getAllEnchantmentLevels(ItemEnchantments enchantments, ItemStack stack, RegistryLookup<Enchantment> lookup) {
        var mutableEnchantments = new ItemEnchantments.Mutable(enchantments);
        var event = new GetEnchantmentLevelEvent(stack, mutableEnchantments, null, lookup);
        NeoForge.EVENT_BUS.post(event);
        return mutableEnchantments.toImmutable();
    }
}

/*
 * Copyright (c) Forge Development LLC and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.common.extensions;

import java.util.Collection;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import com.wildminds.port.neoforged.neoforge.common.SoundAction;
import com.wildminds.port.neoforged.neoforge.entity.PartEntity;
import com.wildminds.port.neoforged.neoforge.fluids.FluidType;
import com.wildminds.port.neoforged.neoforge.fluids.InFluidPredicate;
import org.jspecify.annotations.Nullable;

public interface IEntityExtension {
    private Entity self() {
        return (Entity) this;
    }

    @Nullable
    default Collection<ItemEntity> captureDrops() {

        throw new IllegalStateException("EntityMixin not applied");

    }

    default Collection<ItemEntity> captureDrops(@Nullable Collection<ItemEntity> captureDrops) {

        throw new IllegalStateException("EntityMixin not applied");

    }

    /**
     * Returns a NBTTagCompound that can be used to store custom data for this entity.
     * It will be written, and read from disc, so it persists over world saves.
     *
     * @return A NBTTagCompound
     */
    default CompoundTag getPersistentData() {
        throw new IllegalStateException("EntityMixin not applied");
    }

    /**
     * Used in model rendering to determine if the entity riding this entity should be in the 'sitting' position.
     *
     * @return false to prevent an entity that is mounted to this entity from displaying the 'sitting' animation.
     */
    default boolean shouldRiderSit() {
        return true;
    }

    /**
     * If a rider of this entity can interact with this entity. Should return true on the
     * ridden entity if so.
     *
     * @return if the entity can be interacted with from a rider
     */
    default boolean canRiderInteract() {
        return false;
    }

    /**
     * Returns whether the entity can ride in this vehicle under the fluid.
     *
     * @param type  the type of the fluid
     * @param rider the entity riding the vehicle
     * @return {@code true} if the vehicle can be ridden in under this fluid,
     *         {@code false} otherwise
     */
    default boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
        return type.canRideVehicleUnder(self(), rider);
    }

    /**
     * Checks if this {@link Entity} can trample a {@link Block}.
     *
     * @param pos          The block pos
     * @param fallDistance The fall distance
     * @return {@code true} if this entity can trample, {@code false} otherwise
     */
    default boolean canTrample(ServerLevel level, BlockState state, BlockPos pos, double fallDistance) {
        Entity self = self();
        return level.getRandom().nextFloat() < fallDistance - 0.5F && self instanceof net.minecraft.world.entity.LivingEntity
                && (self instanceof net.minecraft.world.entity.player.Player || com.wildminds.port.neoforged.neoforge.event.EventHooks.canEntityGrief(level, self))
                && self.getBbWidth() * self.getBbWidth() * self.getBbHeight() > 0.512F;
    }

    /**
     * Returns The classification of this entity
     *
     * @param forSpawnCount If this is being invoked to check spawn count caps.
     * @return If the creature is of the type provided
     */
    default MobCategory getClassification(boolean forSpawnCount) {
        return self().getType().getCategory();
    }

    /**
     * Gets whether this entity has been added to a world (for tracking). Specifically
     * between the times when an entity is added to a world and the entity being removed
     * from the world's tracked lists.
     *
     * @return True if this entity is being tracked by a world
     */
    default boolean isAddedToLevel() {
        throw new IllegalStateException("EntityMixin not applied");
    }

    /**
     * Called after the entity has been added to the world's ticking list.
     */
    default void onAddedToLevel() {
        throw new IllegalStateException("EntityMixin not applied");
    }

    /**
     * Called after the entity has been removed to the world's ticking list.
     */
    default void onRemovedFromLevel() {
        throw new IllegalStateException("EntityMixin not applied");
    }

    /**
     * Revives an entity that has been removed from a world.
     * Used as replacement for entity.removed = true. Having it as a function allows
     * the entity to react to being revived.
     */
    default void revive() {
        ((com.wildminds.port.neoforged.mixin.EntityAccess) self()).neoport$unsetRemoved();
    }

    /**
     * This is used to specify that your entity has multiple individual parts, such as the Vanilla Ender Dragon.
     *
     * See {@link EnderDragon} for an example implementation.
     *
     * @return true if this is a multipart entity.
     */
    default boolean isMultipartEntity() {
        return false;
    }

    /**
     * Gets the individual sub parts that make up this entity.
     *
     * The entities returned by this method are NOT saved to the world in nay way, they exist as an extension
     * of their host entity. The child entity does not track its server-side(or client-side) counterpart, and
     * the host entity is responsible for moving and managing these children.
     *
     * Only used if {@link #isMultipartEntity()} returns true.
     *
     * See {@link EnderDragon} for an example implementation.
     *
     * @return The child parts of this entity. The value to be returned here should be cached.
     */
    @Nullable
    default PartEntity<?>[] getParts() {
        return null;
    }

    /// Returns the height of the fluid type in relation to the bounding box of
    /// the entity. If the entity is not in the fluid type, then `0`
    /// is returned.
    ///
    /// @param type the type of the fluid
    /// @return the height of the fluid compared to the entity
    default double getFluidTypeHeight(FluidType type) {
        return com.wildminds.port.neoforged.neoforge.fluids.EntityFluids.height(self(), type);
    }

    /// Returns the fluid type which is the highest on the bounding box of
    /// the entity.
    ///
    /// @return the fluid type which is the highest on the bounding box of
    ///         the entity
    default FluidType getMaxHeightFluidType() {
        return com.wildminds.port.neoforged.neoforge.fluids.EntityFluids.maxHeightType(self());
    }

    /// Returns whether the entity is within the fluid type of the state.
    ///
    /// @param state the state of the fluid
    /// @return `true` if the entity is within the fluid type of the state, `false` otherwise
    default boolean isInFluidType(FluidState state) {
        return this.isInFluidType(state.getFluidType());
    }

    /// Returns whether the entity is within the fluid type.
    ///
    /// @param type the type of the fluid
    /// @return `true` if the entity is within the fluid type, `false` otherwise
    default boolean isInFluidType(FluidType type) {
        return this.getFluidTypeHeight(type) > 0.0D;
    }

    /// Returns whether any fluid type the entity is currently in matches
    /// the specified condition.
    ///
    /// @param predicate a test taking in the fluid type and its height
    /// @return `true` if a fluid type meets the condition, `false` otherwise
    default boolean isInFluidType(InFluidPredicate<Entity> predicate) {
        return com.wildminds.port.neoforged.neoforge.fluids.EntityFluids.matching(self(), predicate);
    }

    /// Returns whether the entity is in a fluid.
    ///
    /// @return `true` if the entity is in a fluid, `false` otherwise
    default boolean isInFluidType() {
        return !com.wildminds.port.neoforged.neoforge.fluids.EntityFluids.heights(self()).isEmpty();
    }

    /// Returns the first fluid that is on the entity's eyes.
    ///
    /// @return the first fluid that is on the entity's eyes
    default FluidType getFirstEyeInFluidType() {
        return java.util.Objects.requireNonNullElse(com.wildminds.port.neoforged.neoforge.fluids.EntityFluids.eyeType(self()), com.wildminds.port.neoforged.neoforge.common.NeoForgeMod.EMPTY_TYPE.value());
    }

    /// Returns whether the fluid is on the entity's eyes.
    ///
    /// @return `true` if the fluid is on the entity's eyes, `false` otherwise
    default boolean isEyeInFluidType(FluidType type) {
        return com.wildminds.port.neoforged.neoforge.fluids.EntityFluids.eyeType(self()) == type;
    }

    /// Returns whether the entity can start swimming in the fluid.
    ///
    /// @return `true` if the entity can start swimming, `false` otherwise
    default boolean canStartSwimming() {
        return canStartSwimmingIn(self(), (entity, type, _) -> {
            return entity.canSwimInFluidType(type) && entity.canSwimInFluidType(entity.level().getFluidState(entity.blockPosition()).getFluidType());
        });
    }

    /**
     * Returns how much the velocity of the fluid should be scaled by
     * when applied to an entity.
     *
     * @param type the type of the fluid
     * @return a scalar to multiply to the fluid velocity
     */
    default double getFluidMotionScale(FluidType type) {
        return type.motionScale(self());
    }

    /**
     * Returns whether the fluid can push an entity.
     *
     * @param type the type of the fluid
     * @return {@code true} if the entity can be pushed by the fluid, {@code false} otherwise
     */
    default boolean isPushedByFluid(FluidType type) {
        return self().isPushedByFluid() && type.canPushEntity(self());
    }

    /**
     * Returns whether the entity can swim in the fluid.
     *
     * @param type the type of the fluid
     * @return {@code true} if the entity can swim in the fluid, {@code false} otherwise
     */
    default boolean canSwimInFluidType(FluidType type) {
        return type.canSwim(self());
    }

    /**
     * Returns whether the entity can be extinguished by this fluid.
     *
     * @param type the type of the fluid
     * @return {@code true} if the entity can be extinguished, {@code false} otherwise
     */
    default boolean canFluidExtinguish(FluidType type) {
        return type.canExtinguish(self());
    }

    /**
     * Returns how much the fluid should scale the damage done to a falling
     * entity when hitting the ground per tick.
     *
     * <p>Implementation: If the entity is in many fluids, the smallest modifier
     * is applied.
     *
     * @param type the type of the fluid
     * @return a scalar to multiply to the fall damage
     */
    default float getFluidFallDistanceModifier(FluidType type) {
        return type.getFallDistanceModifier(self());
    }

    /**
     * Returns whether the entity can be hydrated by this fluid.
     *
     * <p>Hydration is an arbitrary word which depends on the entity.
     *
     * @param type the type of the fluid
     * @return {@code true} if the entity can be hydrated, {@code false}
     *         otherwise
     */
    default boolean canHydrateInFluidType(FluidType type) {
        return type.canHydrate(self());
    }

    /**
     * Returns a sound to play when a certain action is performed by the
     * entity in the fluid. If no sound is present, then the sound will be
     * {@code null}.
     *
     * @param type   the type of the fluid
     * @param action the action being performed
     * @return the sound to play when performing the action
     */
    @Nullable
    default SoundEvent getSoundFromFluidType(FluidType type, SoundAction action) {
        return type.getSound(self(), action);
    }

    /**
     * Returns whether this {@link Entity} has custom outline rendering behavior which does
     * not use the existing automatic outline rendering based on {@link Entity#isCurrentlyGlowing()}
     * and the entity's team color.
     *
     * @param player the local player currently viewing this {@code Entity}
     * @return {@code true} to enable outline processing
     */
    default boolean hasCustomOutlineRendering(Player player) {
        return false;
    }

    /**
     * Sends the pairing data to the client.
     *
     * @param serverPlayer  The player to send the data to.
     * @param bundleBuilder Callback to add a custom payload to the packet.
     */
    default void sendPairingData(ServerPlayer serverPlayer, Consumer<CustomPacketPayload> bundleBuilder) {
        // NeoForge's complex-spawn payload has no Fabric counterpart: entities that need extra spawn data send it themselves
    }

    private static boolean canStartSwimmingIn(Entity entity, InFluidPredicate<Entity> predicate) {
        FluidType eye = com.wildminds.port.neoforged.neoforge.fluids.EntityFluids.eyeType(entity);
        return eye != null && predicate.test(entity, eye, entity.getEyeHeight());
    }

    /** NeoForge's Entity#getCapability (patched into Entity). */
    default <T, C extends @Nullable Object> @Nullable T getCapability(com.wildminds.port.neoforged.neoforge.capabilities.EntityCapability<T, C> capability, C context) {
        return capability.getCapability(self(), context);
    }

    default <T> @Nullable T getCapability(com.wildminds.port.neoforged.neoforge.capabilities.EntityCapability<T, @Nullable Void> capability) {
        return capability.getCapability(self(), null);
    }
}

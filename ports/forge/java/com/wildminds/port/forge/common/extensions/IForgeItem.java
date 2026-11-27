package com.wildminds.port.forge.common.extensions;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.wildminds.port.forge.client.extensions.common.IClientItemExtensions;
import com.wildminds.port.forge.common.ToolAction;
import com.wildminds.port.forge.common.capabilities.ICapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Consumer;

/**
 * The item hooks Forge 1.20.1 adds to Item. Injected into Item (fabric.mod.json, loom:injected_interfaces), so ported items
 * override them as on Forge; the port's mixins call the ones that change behaviour (durability, attribute modifiers, tool
 * actions, capabilities, crafting remainders, entity replacement).
 */
public interface IForgeItem {
    private Item self() {
        return (Item) this;
    }

    @Nullable
    default ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return null;
    }

    default void initializeClient(Consumer<IClientItemExtensions> consumer) {
    }

    default Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return ImmutableMultimap.of();
    }

    default boolean canPerformAction(ItemStack stack, ToolAction action) {
        return false;
    }

    // ---- durability (26.2 keeps these in components; the port's ItemStack mixin asks the item first) ----

    default int getMaxDamage(ItemStack stack) {
        return stack.getOrDefault(net.minecraft.core.component.DataComponents.MAX_DAMAGE, 0);
    }

    default int getDamage(ItemStack stack) {
        return stack.getOrDefault(net.minecraft.core.component.DataComponents.DAMAGE, 0);
    }

    default void setDamage(ItemStack stack, int damage) {
        stack.set(net.minecraft.core.component.DataComponents.DAMAGE, Math.max(0, damage));
    }

    default boolean isDamageable(ItemStack stack) {
        return getMaxDamage(stack) > 0;
    }

    default <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<T> onBroken) {
        return amount;
    }

    default boolean canBeDepleted() {
        return false;
    }

    default boolean isRepairable(ItemStack stack) {
        return false;
    }

    default int getMaxStackSize(ItemStack stack) {
        return stack.getOrDefault(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 64);
    }

    // ---- enchanting ----

    default boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return true;
    }

    default boolean canApplyAtEnchantingTable(ItemStack stack, Holder<Enchantment> enchantment) {
        return true;
    }

    default int getEnchantmentLevel(ItemStack stack, Holder<Enchantment> enchantment) {
        return stack.getEnchantments().getLevel(enchantment);
    }

    default Map<Holder<Enchantment>, Integer> getAllEnchantments(ItemStack stack) {
        Map<Holder<Enchantment>, Integer> out = new java.util.LinkedHashMap<>();
        stack.getEnchantments().entrySet().forEach(e -> out.put(e.getKey(), e.getIntValue()));
        return out;
    }

    default int getEnchantmentValue(ItemStack stack) {
        return 0;
    }

    // ---- use, mining, combat ----

    default boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return false;
    }

    default boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        return false;
    }

    default void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
    }

    default boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        return false;
    }

    default boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        return false;
    }

    default boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return ItemStack.isSameItem(oldStack, newStack);
    }

    default boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.level.LevelReader level, BlockPos pos, Player player) {
        return false;
    }

    default boolean isEnderMask(ItemStack stack, Player player, EnderMan enderman) {
        return false;
    }

    // ---- crafting, entities, misc ----

    default ItemStack getCraftingRemainingItem(ItemStack stack) {
        var template = self().getCraftingRemainder();
        return template == null ? ItemStack.EMPTY : template.create();
    }

    default boolean hasCraftingRemainingItem(ItemStack stack) {
        return !getCraftingRemainingItem(stack).isEmpty();
    }

    default int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        return -1;
    }

    default boolean hasCustomEntity(ItemStack stack) {
        return false;
    }

    @Nullable
    default Entity createEntity(Level level, Entity location, ItemStack stack) {
        return null;
    }

    default boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        return false;
    }

    default void onDestroyed(ItemEntity itemEntity, DamageSource source) {
    }

    default int getEntityLifespan(ItemStack stack, Level level) {
        return 6000;
    }

    default boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return !oldStack.equals(newStack);
    }

    default boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !ItemStack.isSameItemSameComponents(oldStack, newStack);
    }

    default boolean isNotReplaceableByPickAction(ItemStack stack, Player player, int inventorySlot) {
        return false;
    }

    @Nullable
    default String getCreatorModId(ItemStack stack) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(self()).getNamespace();
    }

    default int getDefaultTooltipHideFlags(ItemStack stack) {
        return 0;
    }

    @Nullable
    default String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return null;
    }

    @Nullable
    default EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return null;
    }

    default boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) {
        return false;
    }

    default boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return false;
    }

    default boolean isPiglinCurrency(ItemStack stack) {
        return false;
    }

    /** 1.20.1's Item.verifyTagAfterLoad (gone in 26.2). */
    default void verifyTagAfterLoad(CompoundTag tag) {
    }
}

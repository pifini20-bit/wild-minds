package com.otectus.immersivesmithing.recipe;

import com.otectus.immersivesmithing.port.Nbt;
import com.otectus.immersivesmithing.quality.QualityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.List;

/** Structural upgrades transfer reviewed personal/equipment fields; target defaults and capabilities stay authoritative. */
public final class UpgradeStackData {
    /** Fabric 26.2 port: the 1.20.1 NBT fields (RepairCost, Trim, display, banner patterns...) are components now. */
    private static final List<DataComponentType<?>> FIELDS = List.of(DataComponents.REPAIR_COST, DataComponents.TRIM,
            DataComponents.CUSTOM_MODEL_DATA, DataComponents.UNBREAKABLE, DataComponents.CUSTOM_NAME, DataComponents.LORE,
            DataComponents.DYED_COLOR, DataComponents.BANNER_PATTERNS, DataComponents.BASE_COLOR, DataComponents.TOOLTIP_DISPLAY);

    public static void transfer(ItemStack base, ItemStack target) {
        for (DataComponentType<?> type : FIELDS) copyIfAbsent(type, base, target);
        // Heraldry uses vanilla banner state. Never transfer block inventories or arbitrary block-entity payloads.
        ItemEnchantments from = base.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!from.isEmpty()) {
            ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
            for (var entry : from.entrySet()) merged.upgrade(entry.getKey(), entry.getIntValue());
            target.set(DataComponents.ENCHANTMENTS, merged.toImmutable());
        }
        transferWear(base, target);
        // A structural upgrade receives new scores and maker at quenching, but cannot erase fractional wear.
        CompoundTag quality = Nbt.element(base, QualityData.ROOT);
        if (quality != null && quality.contains(QualityData.CARRY)) {
            double carry = quality.getDoubleOr(QualityData.CARRY, 0.0D);
            if (Double.isFinite(carry) && carry >= 0 && carry < 1) Nbt.withElement(target, QualityData.ROOT, root -> root.putDouble(QualityData.CARRY, carry));
        }
    }

    private static <T> void copyIfAbsent(DataComponentType<T> type, ItemStack from, ItemStack to) {
        if (from.has(type) && java.util.Objects.equals(to.get(type), to.getItem().components().get(type))) to.set(type, from.get(type));
    }

    /** Equal durability keeps exact damage. Otherwise round wear upward; a reverse conversion cannot repair the piece. */
    public static void transferWear(ItemStack source, ItemStack target) {
        if (!source.isDamageableItem() || !target.isDamageableItem()) return;
        long damage = Math.max(0, source.getDamageValue());
        if (source.getMaxDamage() != target.getMaxDamage()) {
            damage = (damage * target.getMaxDamage() + source.getMaxDamage() - 1L) / source.getMaxDamage();
        }
        target.setDamageValue(Math.max(target.getDamageValue(), (int) Math.min(target.getMaxDamage(), damage)));
    }

    private UpgradeStackData() {}
}

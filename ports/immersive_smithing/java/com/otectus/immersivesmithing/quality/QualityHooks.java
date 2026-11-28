package com.otectus.immersivesmithing.quality;

import com.otectus.immersivesmithing.port.Nbt;
import com.google.common.collect.Multimap;
import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.api.IShieldSmithingHandler;
import com.otectus.immersivesmithing.api.ISmithingEfficacyHandler;
import com.otectus.immersivesmithing.api.ImmersiveSmithingAPI;
import com.otectus.immersivesmithing.config.ServerConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import com.otectus.immersivesmithing.port.ItemAttributeModifierEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Applies quality to arbitrary items without replacing their definitions: attribute differences are added
 * next to the item's own modifiers, mining speed is multiplied from the computed baseline, and durability is
 * converted per damage event (see {@link #adjustDamage}).
 */
public final class QualityHooks {
    private static final Map<EquipmentSlot, Identifier> ATTACK_IDS = ids("attack_damage");
    private static final Map<EquipmentSlot, Identifier> ARMOR_IDS = ids("armor");
    private static final Map<EquipmentSlot, Identifier> TOUGHNESS_IDS = ids("armor_toughness");

    private static Map<EquipmentSlot, Identifier> ids(String attribute) {
        Map<EquipmentSlot, Identifier> map = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            map.put(slot, ImmersiveSmithing.id("quality/" + attribute + "/" + slot.getName()));
        }
        return map;
    }

    public static void register() {
    }

    public static void onAttributeModifiers(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        Optional<QualityData> data = QualityData.get(stack);
        if (data.isEmpty() || ImmersiveSmithingAPI.isExcluded(stack) || com.otectus.immersivesmithing.compat.epicknights.ExternalWorkflow.owns(stack)) return;
        QualityData quality = data.get();
        double efficacy = QualityCalculator.efficacyMultiplier(quality);
        if (Math.abs(efficacy - 1.0) < 1.0E-6) return;

        try {
            for (ISmithingEfficacyHandler handler : ImmersiveSmithingAPI.efficacyHandlers()) {
                if (handler.handles(stack)) {
                    handler.modifyAttributes(event, quality, efficacy);
                    return;
                }
            }
            if (isShield(stack)) {
                for (IShieldSmithingHandler handler : ImmersiveSmithingAPI.shieldHandlers()) {
                    if (handler.handles(stack)) {
                        handler.applyShieldEfficacy(event, quality, efficacy);
                        return;
                    }
                }
                return; // shields are efficacy-neutral unless a handler says otherwise
            }

            EquipmentSlot slot = event.getSlotType();
            Multimap<Holder<Attribute>, AttributeModifier> original = event.getOriginalModifiers();

            double armor = additions(original, Attributes.ARMOR);
            if (armor > 0) {
                event.addModifier(Attributes.ARMOR, new AttributeModifier(ARMOR_IDS.get(slot), armor * (efficacy - 1.0), AttributeModifier.Operation.ADD_VALUE));
                double toughness = additions(original, Attributes.ARMOR_TOUGHNESS);
                if (toughness > 0 && ServerConfig.get(ServerConfig.SCALE_ARMOR_TOUGHNESS)) {
                    event.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(TOUGHNESS_IDS.get(slot), toughness * (efficacy - 1.0), AttributeModifier.Operation.ADD_VALUE));
                }
            }

            if (slot == EquipmentSlot.MAINHAND) {
                double damage = additions(original, Attributes.ATTACK_DAMAGE);
                if (damage > 0) {
                    double multiplier = isMiningTool(stack) ? QualityCalculator.toolAttackMultiplier(efficacy) : efficacy;
                    // Scale the full displayed damage (the player's base 1.0 plus the item's bonus).
                    double delta = (damage + 1.0) * (multiplier - 1.0);
                    event.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(ATTACK_IDS.get(slot), delta, AttributeModifier.Operation.ADD_VALUE));
                }
            }
        } catch (RuntimeException e) {
            ImmersiveSmithing.LOGGER.debug("Could not apply smithing efficacy to {}: {}", stack, e.toString());
        }
    }

    /** The player's mining speed with quality applied (Fabric 26.2 port: from PlayerBreakSpeedMixin). */
    public static float breakSpeed(Player player, BlockState state, float speed) {
        ItemStack stack = player.getMainHandItem();
        Optional<QualityData> data = QualityData.get(stack);
        if (data.isEmpty() || ImmersiveSmithingAPI.isExcluded(stack) || com.otectus.immersivesmithing.compat.epicknights.ExternalWorkflow.owns(stack)) return speed;
        double efficacy = QualityCalculator.efficacyMultiplier(data.get());
        try {
            for (ISmithingEfficacyHandler handler : ImmersiveSmithingAPI.efficacyHandlers()) {
                if (handler.handles(stack)) return handler.modifyBreakSpeed(stack, state, speed, efficacy);
            }
            if (stack.getDestroySpeed(state) > 1.0F) return (float) (speed * efficacy);
        } catch (RuntimeException e) {
            ImmersiveSmithing.LOGGER.debug("Could not apply smithing mining speed to {}: {}", stack, e.toString());
        }
        return speed;
    }

    /**
     * Durability conversion: rather than changing an item's maximum durability (which arbitrary modded items
     * may read directly), each incoming damage point is scaled by 1 / multiplier. The fractional remainder is
     * kept in the stack's quality compound so the conversion is deterministic. Unbreaking and Mending run
     * unchanged on top of this. Called from {@code ItemStackMixin} at the head of {@code ItemStack#hurt}.
     */
    public static int adjustDamage(ItemStack stack, int amount) {
        if (amount <= 0) return amount;
        CompoundTag tag = Nbt.tag(stack);
        if (tag == null || !tag.contains(QualityData.ROOT)) return amount;
        Optional<QualityData> data = QualityData.get(stack);
        if (data.isEmpty() || ImmersiveSmithingAPI.isExcluded(stack) || com.otectus.immersivesmithing.compat.epicknights.ExternalWorkflow.owns(stack)) return amount;
        double multiplier = Math.max(0.01, QualityCalculator.durabilityMultiplier(data.get()));
        if (Math.abs(multiplier - 1.0) < 1.0E-6) return amount;
        CompoundTag root = tag.getCompoundOrEmpty(QualityData.ROOT);
        double carry = root.getDoubleOr(QualityData.CARRY, 0.0D) + amount / multiplier;
        int applied = (int) Math.floor(carry);
        double rest = carry - applied;
        Nbt.withElement(stack, QualityData.ROOT, r -> r.putDouble(QualityData.CARRY, rest));
        return applied;
    }

    private static double additions(Multimap<Holder<Attribute>, AttributeModifier> modifiers, Holder<Attribute> attribute) {
        double sum = 0;
        for (AttributeModifier m : modifiers.get(attribute)) {
            if (m.operation() == AttributeModifier.Operation.ADD_VALUE) sum += m.amount();
        }
        return sum;
    }

    public static boolean isMiningTool(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
    }

    /** Shields stay efficacy-neutral; a weapon that can also block is still a weapon (see EquipmentClassifier). */
    public static boolean isShield(ItemStack stack) {
        return com.otectus.immersivesmithing.minigame.EquipmentClassifier.isShield(stack);
    }

    private QualityHooks() {}
}

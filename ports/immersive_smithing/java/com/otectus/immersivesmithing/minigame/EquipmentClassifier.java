package com.otectus.immersivesmithing.minigame;

import com.otectus.immersivesmithing.port.Port;
import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.api.IEquipmentClassifier;
import com.otectus.immersivesmithing.api.ImmersiveSmithingAPI;
import com.otectus.immersivesmithing.registry.ModTags;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.TridentItem;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

/** Decides which equipment is smithable and which anvil pattern family an item uses. */
public final class EquipmentClassifier {
    public static final Identifier SWORD = ImmersiveSmithing.id("sword");
    public static final Identifier AXE = ImmersiveSmithing.id("axe");
    public static final Identifier PICKAXE = ImmersiveSmithing.id("pickaxe");
    public static final Identifier SHOVEL = ImmersiveSmithing.id("shovel");
    public static final Identifier HOE = ImmersiveSmithing.id("hoe");
    public static final Identifier GENERIC_TOOL = ImmersiveSmithing.id("generic_tool");
    public static final Identifier HELMET = ImmersiveSmithing.id("helmet");
    public static final Identifier CHESTPLATE = ImmersiveSmithing.id("chestplate");
    public static final Identifier LEGGINGS = ImmersiveSmithing.id("leggings");
    public static final Identifier BOOTS = ImmersiveSmithing.id("boots");
    public static final Identifier SHIELD = ImmersiveSmithing.id("shield");
    public static final Identifier GENERIC_WEAPON = ImmersiveSmithing.id("generic_weapon");
    public static final Identifier GENERIC_ARMOR = ImmersiveSmithing.id("generic_armor");
    public static final Identifier GENERIC_EQUIPMENT = ImmersiveSmithing.id("generic_equipment");

    /** Closest anvil pattern family for an item. Integrations and pattern category tags take precedence. */
    public static Identifier classify(ItemStack stack) {
        for (IEquipmentClassifier classifier : ImmersiveSmithingAPI.classifiers()) {
            try {
                Identifier id = classifier.classify(stack);
                if (id != null) return id;
            } catch (RuntimeException e) {
                ImmersiveSmithing.LOGGER.debug("Equipment classifier failed for {}: {}", stack, e.toString());
            }
        }
        Identifier byCategory = PatternRegistry.anvilPatternForCategories(stack);
        if (byCategory != null) return byCategory;

        Item item = stack.getItem();
        if (stack.is(ItemTags.SWORDS)) return SWORD;
        if (stack.is(ItemTags.PICKAXES)) return PICKAXE;
        if (item instanceof AxeItem || stack.is(ItemTags.AXES)) return AXE;
        if (item instanceof ShovelItem || stack.is(ItemTags.SHOVELS)) return SHOVEL;
        if (item instanceof HoeItem || stack.is(ItemTags.HOES)) return HOE;
        EquipmentSlot armorSlot = armorSlot(stack);
        if (armorSlot != null) {
            return switch (armorSlot) {
                case HEAD -> HELMET;
                case CHEST -> CHESTPLATE;
                case LEGS -> LEGGINGS;
                case FEET -> BOOTS;
                default -> GENERIC_ARMOR;
            };
        }
        if (isShield(stack)) return SHIELD;
        // Fabric 26.2 port: no tool actions or tiered items; a mining tool is one with the tool component
        if (isDigger(stack) || item instanceof ShearsItem || stack.is(ConventionalItemTags.TOOLS)) return GENERIC_TOOL;
        if (hasAttackDamage(stack)) return GENERIC_WEAPON;
        if (stack.is(ConventionalItemTags.ARMORS)) return GENERIC_ARMOR;
        return GENERIC_EQUIPMENT;
    }

    /**
     * Whether an item may be considered by automatic detection at all. Recipe analysis still has to find a
     * single metal family before anything is generated.
     */
    public static boolean isCandidate(ItemStack stack) {
        if (stack.isEmpty() || ImmersiveSmithingAPI.isExcluded(stack)) return false;
        if (stack.is(ModTags.NON_SMITHABLE_EQUIPMENT)) return false;
        if (stack.is(ModTags.SMITHABLE_EQUIPMENT) || stack.is(ModTags.SMITHABLE_SHIELDS)) return true;
        Item item = stack.getItem();
        if (stack.getMaxStackSize() != 1 || !stack.isDamageableItem()) return false;
        if (item instanceof ProjectileWeaponItem || item instanceof FishingRodItem || item instanceof TridentItem) return false;
        if (stack.is(ConventionalItemTags.BOW_TOOLS) || stack.is(ConventionalItemTags.CROSSBOW_TOOLS)
                || stack.is(ConventionalItemTags.FISHING_ROD_TOOLS) || stack.is(ConventionalItemTags.TRIDENT_TOOLS)) return false;
        if (isShield(stack)) return !stack.is(ModTags.NON_SMITHABLE_SHIELDS);
        return isDigger(stack)
                || hasAttackDamage(stack)
                || item instanceof ShearsItem
                || armorSlot(stack) != null
                || stack.is(ConventionalItemTags.TOOLS)
                || stack.is(ConventionalItemTags.ARMORS)
                || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES)
                || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
    }

    /** {@link #whyNotCandidate} for items that are no equipment at all (they stack or never wear): not worth a report line. */
    public static final String NOT_EQUIPMENT = "not equipment: it stacks or does not wear";

    /** Why automatic detection does not consider an item, or null when it does ({@link #isCandidate}). */
    @org.jetbrains.annotations.Nullable
    public static String whyNotCandidate(ItemStack stack) {
        if (isCandidate(stack)) return null;
        if (stack.isEmpty()) return NOT_EQUIPMENT;
        if (ImmersiveSmithingAPI.isExcluded(stack)) return "excluded from smithing by another mod (API exclusion)";
        if (stack.is(ModTags.NON_SMITHABLE_EQUIPMENT)) return "tagged #" + ModTags.NON_SMITHABLE_EQUIPMENT.location();
        Item item = stack.getItem();
        if (stack.getMaxStackSize() != 1 || !stack.isDamageableItem()) return NOT_EQUIPMENT;
        if (item instanceof ProjectileWeaponItem || item instanceof FishingRodItem || item instanceof TridentItem
                || stack.is(ConventionalItemTags.BOW_TOOLS) || stack.is(ConventionalItemTags.CROSSBOW_TOOLS)
                || stack.is(ConventionalItemTags.FISHING_ROD_TOOLS) || stack.is(ConventionalItemTags.TRIDENT_TOOLS)) {
            return "bows, crossbows, fishing rods and tridents are forged only when tagged #" + ModTags.SMITHABLE_EQUIPMENT.location();
        }
        if (isShield(stack)) return "tagged #" + ModTags.NON_SMITHABLE_SHIELDS.location();
        return "not recognised as a weapon, tool, armour piece or shield (tag it #" + ModTags.SMITHABLE_EQUIPMENT.location() + ")";
    }

    /** The datapack switch behind {@link #whyNotCandidate}, for the report's selectors; null when no tag or exclusion decided. */
    @org.jetbrains.annotations.Nullable
    public static String candidacySelector(ItemStack stack) {
        if (stack.isEmpty() || isCandidate(stack)) return null;
        if (ImmersiveSmithingAPI.isExcluded(stack)) return "API exclusion";
        if (stack.is(ModTags.NON_SMITHABLE_EQUIPMENT)) return "#" + ModTags.NON_SMITHABLE_EQUIPMENT.location();
        if (isShield(stack) && stack.is(ModTags.NON_SMITHABLE_SHIELDS)) return "#" + ModTags.NON_SMITHABLE_SHIELDS.location();
        return null;
    }

    /**
     * Shields, including anything that blocks like one. A weapon that can also block (Epic Knights' swords) stays a
     * weapon: it deals attack damage of its own, so quality scales that damage.
     */
    public static boolean isShield(ItemStack stack) {
        var role = com.otectus.immersivesmithing.compat.epicknights.EpicEquipment.role(stack);
        if (role == com.otectus.immersivesmithing.compat.epicknights.EpicEquipment.Role.WEAPON) return false;
        if (role == com.otectus.immersivesmithing.compat.epicknights.EpicEquipment.Role.SHIELD) return true;
        if (stack.getItem() instanceof ShieldItem || stack.is(ConventionalItemTags.SHIELD_TOOLS) || stack.is(ModTags.SMITHABLE_SHIELDS)) return true;
        return stack.has(DataComponents.BLOCKS_ATTACKS) && !hasOwnAttackDamage(stack);
    }

    /** Main-hand attack damage the item itself grants. Read without firing ItemAttributeModifierEvent (safe inside it). */
    public static boolean hasOwnAttackDamage(ItemStack stack) {
        try {
            return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                    .anyMatch(e -> e.attribute().is(Attributes.ATTACK_DAMAGE) && e.slot().test(EquipmentSlot.MAINHAND) && e.modifier().amount() > 0);
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static EquipmentSlot armorSlot(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.slot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR) return null;
        EquipmentSlot slot = equippable.slot();
        boolean armor = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                .anyMatch(e -> e.attribute().is(Attributes.ARMOR) && e.slot().test(slot));
        return armor ? slot : null;
    }

    private static boolean isDigger(ItemStack stack) {
        return stack.has(DataComponents.TOOL) && !stack.is(ItemTags.SWORDS);
    }

    private static boolean hasAttackDamage(ItemStack stack) {
        return Port.hasAttackDamage(stack);
    }

    private EquipmentClassifier() {}
}

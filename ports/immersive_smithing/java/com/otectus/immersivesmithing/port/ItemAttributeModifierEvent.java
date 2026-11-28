package com.otectus.immersivesmithing.port;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.ArrayList;
import java.util.List;

/**
 * Forge's ItemAttributeModifierEvent (Immersive Smithing port): the stack's own modifiers for a slot, and the modifiers
 * a handler adds. Raised by mixin/ItemStackAttributesMixin from {@code ItemStack.forEachModifier}.
 */
public final class ItemAttributeModifierEvent {
    public record Added(Holder<Attribute> attribute, AttributeModifier modifier) {}

    private final ItemStack stack;
    private final EquipmentSlot slot;
    private Multimap<Holder<Attribute>, AttributeModifier> original;
    private final List<Added> added = new ArrayList<>();

    public ItemAttributeModifierEvent(ItemStack stack, EquipmentSlot slot) {
        this.stack = stack;
        this.slot = slot;
    }

    public ItemStack getItemStack() {
        return this.stack;
    }

    public EquipmentSlot getSlotType() {
        return this.slot;
    }

    public Multimap<Holder<Attribute>, AttributeModifier> getOriginalModifiers() {
        if (this.original == null) {
            this.original = ArrayListMultimap.create();
            ItemAttributeModifiers modifiers = this.stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            for (ItemAttributeModifiers.Entry e : modifiers.modifiers()) {
                if (e.slot().test(this.slot)) this.original.put(e.attribute(), e.modifier());
            }
        }
        return this.original;
    }

    public void addModifier(Holder<Attribute> attribute, AttributeModifier modifier) {
        this.added.add(new Added(attribute, modifier));
    }

    public List<Added> added() {
        return this.added;
    }
}

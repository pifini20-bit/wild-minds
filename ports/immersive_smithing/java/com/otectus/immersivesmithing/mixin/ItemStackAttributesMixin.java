package com.otectus.immersivesmithing.mixin;

import com.otectus.immersivesmithing.port.ItemAttributeModifierEvent;
import com.otectus.immersivesmithing.quality.QualityHooks;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.apache.commons.lang3.function.TriConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BiConsumer;

/** Smithing quality's attribute modifiers, added to the stack's own (Forge's ItemAttributeModifierEvent on 1.20.1). */
@Mixin(ItemStack.class)
public abstract class ItemStackAttributesMixin {
    @Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V", at = @At("TAIL"))
    private void immersive_smithing$quality(EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> consumer, CallbackInfo ci) {
        ItemAttributeModifierEvent event = new ItemAttributeModifierEvent((ItemStack) (Object) this, slot);
        QualityHooks.onAttributeModifiers(event);
        for (ItemAttributeModifierEvent.Added a : event.added()) consumer.accept(a.attribute(), a.modifier());
    }

    @Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V", at = @At("TAIL"))
    private void immersive_smithing$qualityShown(EquipmentSlotGroup group,
                                                 TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display> consumer, CallbackInfo ci) {
        if (group.slots().isEmpty()) return;
        ItemAttributeModifierEvent event = new ItemAttributeModifierEvent((ItemStack) (Object) this, group.slots().getFirst());
        QualityHooks.onAttributeModifiers(event);
        for (ItemAttributeModifierEvent.Added a : event.added()) consumer.accept(a.attribute(), a.modifier(), ItemAttributeModifiers.Display.attributeModifiers());
    }
}

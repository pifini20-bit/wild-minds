package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wildminds.port.neoforged.neoforge.server.ServerLifecycleHooks;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's EnchantmentHelper patch: gameplay enchantment levels (items and the enchantment level events can add to them). */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
    private static void neoport$level(Holder<Enchantment> enchantment, ItemInstance piece, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(piece.getEnchantmentLevel(enchantment));
    }

    @WrapOperation(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object neoport$iterate(ItemStack stack, DataComponentType<?> type, Object fallback, Operation<Object> original) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (type != DataComponents.ENCHANTMENTS || server == null) return original.call(stack, type, fallback);
        return stack.getAllEnchantments(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT));
    }

    @WrapOperation(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private static Object neoport$iterateInSlot(ItemStack stack, DataComponentType<?> type, Operation<Object> original, ItemStack s, EquipmentSlot slot, LivingEntity owner) {
        if (type != DataComponents.ENCHANTMENTS) return original.call(stack, type);
        return stack.getAllEnchantments(owner.registryAccess().lookupOrThrow(Registries.ENCHANTMENT));
    }
}

package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge's ItemStack patch: durability, stack size and attribute modifiers come from the item
 * ({@code IItemExtension}), so tools that keep their stats in their own data (Tinkers') work in vanilla code.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackExtensionMixin {
    @Unique private static final ThreadLocal<LivingEntity> neoport$damageOwner = new ThreadLocal<>();

    @Shadow public abstract Item getItem();

    @Shadow public abstract boolean isDamageableItem();

    @Unique
    private ItemStack neoport$self() {
        return (ItemStack) (Object) this;
    }

    public int getMaxStackSize() {
        return getItem().getMaxStackSize(neoport$self());
    }

    @Inject(method = "isDamaged", at = @At("HEAD"), cancellable = true)
    private void neoport$isDamaged(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(isDamageableItem() && getItem().isDamaged(neoport$self()));
    }

    @Inject(method = "getDamageValue", at = @At("HEAD"), cancellable = true)
    private void neoport$getDamage(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(getItem().getDamage(neoport$self()));
    }

    @Inject(method = "setDamageValue", at = @At("HEAD"), cancellable = true)
    private void neoport$setDamage(int value, CallbackInfo ci) {
        getItem().setDamage(neoport$self(), value);
        ci.cancel();
    }

    @Inject(method = "getMaxDamage", at = @At("HEAD"), cancellable = true)
    private void neoport$getMaxDamage(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(getItem().getMaxDamage(neoport$self()));
    }

    /** Remembers the owner of an equipment slot's item (vanilla only passes players on), for {@code damageItem}. */
    @Inject(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("HEAD"))
    private void neoport$rememberOwner(int amount, LivingEntity owner, EquipmentSlot slot, CallbackInfo ci) {
        neoport$damageOwner.set(owner);
    }

    @Inject(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("RETURN"))
    private void neoport$forgetOwner(int amount, LivingEntity owner, EquipmentSlot slot, CallbackInfo ci) {
        neoport$damageOwner.remove();
    }

    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int neoport$damageItem(int amount, int same, ServerLevel level, @Nullable ServerPlayer player, Consumer<Item> onBreak) {
        LivingEntity owner = player != null ? player : neoport$damageOwner.get();
        return getItem().damageItem(neoport$self(), amount, owner, onBreak);
    }

    @WrapOperation(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object neoport$modifiersByGroup(ItemStack stack, DataComponentType<?> type, Object fallback, Operation<Object> original) {
        return type == DataComponents.ATTRIBUTE_MODIFIERS ? stack.getAttributeModifiers() : original.call(stack, type, fallback);
    }

    @WrapOperation(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object neoport$modifiersBySlot(ItemStack stack, DataComponentType<?> type, Object fallback, Operation<Object> original) {
        return type == DataComponents.ATTRIBUTE_MODIFIERS ? stack.getAttributeModifiers() : original.call(stack, type, fallback);
    }
}

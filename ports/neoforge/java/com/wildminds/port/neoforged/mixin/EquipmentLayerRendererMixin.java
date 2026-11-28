package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.wildminds.port.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import java.util.function.Function;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge's EquipmentLayerRenderer patch: the worn item's client extensions choose the armor model, dye colour, tint
 * per layer and layer texture (Tinkers' plate, slime and travelers' armor).
 */
@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
    private static final String RENDER_LAYERS = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V";

    @Unique private int neoport$layerIndex;

    @Inject(method = RENDER_LAYERS, at = @At("HEAD"))
    private void neoport$resetLayer(CallbackInfo ci) {
        neoport$layerIndex = 0;
    }

    @ModifyVariable(method = RENDER_LAYERS, at = @At("HEAD"), argsOnly = true)
    private Model<?> neoport$armorModel(Model<?> model, EquipmentClientInfo.LayerType layerType, @Local(argsOnly = true) ItemStack stack) {
        return IClientItemExtensions.of(stack).getGenericArmorModel(stack, layerType, model);
    }

    @WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/DyedItemColor;getOrDefault(Lnet/minecraft/world/item/ItemStack;I)I"))
    private int neoport$dyeColor(ItemStack stack, int fallback, Operation<Integer> original) {
        return IClientItemExtensions.of(stack).getDefaultDyeColor(stack);
    }

    @WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;getColorForLayer(Lnet/minecraft/client/resources/model/EquipmentClientInfo$Layer;I)I"))
    private int neoport$layerTint(EquipmentClientInfo.Layer layer, int dyeColor, Operation<Integer> original, @Local(argsOnly = true) ItemStack stack) {
        return IClientItemExtensions.of(stack).getArmorLayerTintColor(stack, layer, neoport$layerIndex++, dyeColor);
    }

    @WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object neoport$layerTexture(Function<Object, Object> lookup, Object key, Operation<Object> original, @Local(argsOnly = true) ItemStack stack,
            @Local(argsOnly = true) EquipmentClientInfo.LayerType type, @Local EquipmentClientInfo.Layer layer) {
        Object texture = original.call(lookup, key);
        return texture instanceof Identifier id ? IClientItemExtensions.of(stack).getArmorTexture(stack, type, layer, id) : texture;
    }
}

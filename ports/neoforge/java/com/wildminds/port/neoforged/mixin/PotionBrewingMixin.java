package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.common.brewing.IBrewingRecipe;
import com.wildminds.port.neoforged.neoforge.common.extensions.PotionBrewingBuilderExtension;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's PotionBrewing patch: item brewing recipes added with {@code Builder#addRecipe} (Tinkers' bottles). */
@Mixin(PotionBrewing.class)
public abstract class PotionBrewingMixin {
    @Inject(method = "isIngredient", at = @At("RETURN"), cancellable = true)
    private void neoport$ingredient(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        for (IBrewingRecipe recipe : PotionBrewingBuilderExtension.RECIPES) {
            if (recipe.isIngredient(stack)) {
                cir.setReturnValue(true);
                return;
            }
        }
    }

    @Inject(method = "isContainer", at = @At("RETURN"), cancellable = true)
    private void neoport$container(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        for (IBrewingRecipe recipe : PotionBrewingBuilderExtension.RECIPES) {
            if (recipe.isInput(stack)) {
                cir.setReturnValue(true);
                return;
            }
        }
    }

    @Inject(method = "hasMix", at = @At("RETURN"), cancellable = true)
    private void neoport$hasMix(ItemStack input, ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        for (IBrewingRecipe recipe : PotionBrewingBuilderExtension.RECIPES) {
            if (!recipe.getOutput(input, ingredient).isEmpty()) {
                cir.setReturnValue(true);
                return;
            }
        }
    }

    @Inject(method = "mix", at = @At("HEAD"), cancellable = true)
    private void neoport$mix(ItemStack ingredient, ItemStack input, CallbackInfoReturnable<ItemStack> cir) {
        for (IBrewingRecipe recipe : PotionBrewingBuilderExtension.RECIPES) {
            ItemStack output = recipe.getOutput(input, ingredient);
            if (!output.isEmpty()) {
                cir.setReturnValue(output);
                return;
            }
        }
    }
}

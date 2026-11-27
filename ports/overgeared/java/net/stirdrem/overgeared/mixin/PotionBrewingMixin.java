package net.stirdrem.overgeared.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.stirdrem.overgeared.config.ServerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chorus fruit goes in the brewing stand's reagent slot while the dragon's breath recipe is on (26.2 port). */
@Mixin(PotionBrewing.class)
public class PotionBrewingMixin {
    @Inject(method = "isIngredient", at = @At("HEAD"), cancellable = true)
    private void overgeared$chorusIsIngredient(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(Items.CHORUS_FRUIT) && ServerConfig.SERVER_CONFIG.isLoaded() && ServerConfig.ENABLE_DRAGON_BREATH_RECIPE.get()) {
            cir.setReturnValue(true);
        }
    }
}

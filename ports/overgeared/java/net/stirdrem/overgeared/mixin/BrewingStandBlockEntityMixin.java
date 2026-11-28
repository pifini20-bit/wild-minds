package net.stirdrem.overgeared.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.stirdrem.overgeared.components.ModComponents;
import net.stirdrem.overgeared.config.ServerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 26.2 has no data-driven brewing (26.3's BrewingRecipe), so, as in Overgeared's 1.20.1 Fabric build, Thick Potion +
 * Chorus Fruit -> Dragon's Breath is added here, and partly used potions keep their remaining uses (and duration
 * scale) when brewed further.
 */
@Mixin(BrewingStandBlockEntity.class)
public class BrewingStandBlockEntityMixin {

    @Unique
    private static final Map<BlockPos, int[]> overgeared$tippedUsedCache = new ConcurrentHashMap<>();

    @Unique
    private static boolean overgeared$dragonBreathOn() {
        return ServerConfig.SERVER_CONFIG.isLoaded() && ServerConfig.ENABLE_DRAGON_BREATH_RECIPE.get();
    }

    @Unique
    private static boolean overgeared$thick(ItemStack stack) {
        if (!stack.is(Items.POTION)) return false;
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.THICK);
    }

    @Unique
    private static boolean overgeared$dragonBreath(NonNullList<ItemStack> items) {
        if (!overgeared$dragonBreathOn() || !items.get(3).is(Items.CHORUS_FRUIT)) return false;
        for (int i = 0; i < 3; i++) if (overgeared$thick(items.get(i))) return true;
        return false;
    }

    @Inject(method = "isBrewable", at = @At("HEAD"), cancellable = true)
    private static void overgeared$brewableDragonBreath(PotionBrewing brewing, NonNullList<ItemStack> items, CallbackInfoReturnable<Boolean> cir) {
        if (overgeared$dragonBreath(items)) cir.setReturnValue(true);
    }

    @Inject(method = "doBrew", at = @At("HEAD"))
    private static void overgeared$beforeBrew(Level level, BlockPos pos, NonNullList<ItemStack> items, CallbackInfo ci) {
        int[] cache = new int[3];
        for (int i = 0; i < 3; i++) {
            Integer tippedUses = items.get(i).get(ModComponents.TIPPED_USES.get());
            cache[i] = (tippedUses != null ? tippedUses : -1);
        }
        overgeared$tippedUsedCache.put(pos.immutable(), cache);
        // Vanilla's mix() finds no recipe for a Dragon's Breath stack and leaves it as it is, so its own loop, the
        // reagent's use and the brewing sound run unchanged
        if (overgeared$dragonBreath(items)) {
            for (int i = 0; i < 3; i++) {
                if (overgeared$thick(items.get(i))) items.set(i, new ItemStack(Items.DRAGON_BREATH));
            }
        }
    }

    @Inject(method = "doBrew", at = @At("TAIL"))
    private static void overgeared$afterBrew(Level level, BlockPos pos, NonNullList<ItemStack> items, CallbackInfo ci) {
        int[] cache = overgeared$tippedUsedCache.remove(pos);
        if (cache == null) return;
        for (int i = 0; i < 3; i++) {
            if (cache[i] == -1) continue;
            ItemStack brewed = items.get(i);
            if (brewed.isEmpty() || brewed.is(Items.DRAGON_BREATH)) continue;
            brewed.set(ModComponents.TIPPED_USES.get(), cache[i]);
            if (brewed.is(Items.POTION)) {
                brewed.set(DataComponents.POTION_DURATION_SCALE, Math.max(0.1f, 1.0f - (cache[i] / 8.0f)));
            } else {
                // As in 1.20.1, splash and lingering potions keep the count but their normal duration
                Float defaultScale = brewed.getItem().components().get(DataComponents.POTION_DURATION_SCALE);
                if (defaultScale != null) brewed.set(DataComponents.POTION_DURATION_SCALE, defaultScale);
                else brewed.remove(DataComponents.POTION_DURATION_SCALE);
            }
        }
    }
}

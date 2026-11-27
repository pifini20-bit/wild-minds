package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.common.extensions.LootPoolExtension;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge's LootPool patch: rolls (and a name, which vanilla pools don't have). */
@Mixin(LootPool.class)
public abstract class LootPoolMixin implements LootPoolExtension {
    @Shadow @Final private NumberProvider rolls;
    @Shadow @Final private NumberProvider bonusRolls;

    @Override
    public String getName() {
        return null;
    }

    @Override
    public NumberProvider getRolls() {
        return rolls;
    }

    @Override
    public NumberProvider getBonusRolls() {
        return bonusRolls;
    }
}

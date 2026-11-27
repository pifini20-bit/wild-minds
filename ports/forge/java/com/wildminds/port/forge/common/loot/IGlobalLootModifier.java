package com.wildminds.port.forge.common.loot;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

/** Forge's global loot modifiers; the port applies them through Fabric's loot drop event (LootModifierManager). */
public interface IGlobalLootModifier {
    Codec<IGlobalLootModifier> DIRECT_CODEC = LootModifierManager.DISPATCH;

    ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generatedLoot, LootContext context);

    Codec<? extends IGlobalLootModifier> codec();
}

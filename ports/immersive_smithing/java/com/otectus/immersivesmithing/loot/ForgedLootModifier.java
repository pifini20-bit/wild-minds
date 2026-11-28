package com.otectus.immersivesmithing.loot;

import com.otectus.immersivesmithing.config.ServerConfig;
import com.otectus.immersivesmithing.quality.QualityData;
import com.otectus.immersivesmithing.quality.QualityEligibility;
import com.otectus.immersivesmithing.quality.RandomQuality;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.List;

/**
 * Grades equipment found in the world. Any loot item that can carry smithing quality (the forge could have made it,
 * or it is a loot, runic or unique weapon in {@code #immersive_smithing:quality_eligible}) and carries none yet receives
 * one, so found gear reads like forged gear. A stack that already has a grade is never touched and no maker's mark is
 * ever written. The band comes from the server config: Standard only by default, so anything Fine or better is someone's work.
 */
public final class ForgedLootModifier {
    /** Fabric 26.2 port: Fabric's MODIFY_DROPS in place of Forge's global loot modifier. */
    public static void register() {
        net.fabricmc.fabric.api.loot.v3.LootTableEvents.MODIFY_DROPS.register((table, context, loot) ->
                table.unwrapKey().ifPresent(key -> apply(key.identifier(), loot, context)));
    }

    private static void apply(Identifier tableId, java.util.List<ItemStack> loot, LootContext context) {
        ServerConfig.LootQualityMode mode = ServerConfig.get(ServerConfig.LOOT_QUALITY_MODE);
        if (mode == ServerConfig.LootQualityMode.OFF || loot.isEmpty()) return;
        if (isExcluded(tableId)) return;
        for (ItemStack stack : loot) {
            if (stack.isEmpty() || QualityData.has(stack) || !QualityEligibility.canCarryQuality(stack)) continue;
            RandomQuality.forLoot(mode, context.getRandom()).apply(stack);
        }
    }

    /** Entries are full table ids or bare namespaces. */
    public static boolean isExcluded(Identifier table) {
        List<String> excluded = ServerConfig.list(ServerConfig.LOOT_QUALITY_EXCLUDED_TABLES);
        if (excluded.isEmpty()) return false;
        String id = table.toString();
        for (String entry : excluded) {
            if (entry.equals(id) || (entry.indexOf(':') < 0 && entry.equals(table.getNamespace()))) return true;
        }
        return false;
    }

    private ForgedLootModifier() {}
}

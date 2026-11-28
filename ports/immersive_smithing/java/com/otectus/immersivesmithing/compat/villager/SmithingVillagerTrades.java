package com.otectus.immersivesmithing.compat.villager;

import com.otectus.immersivesmithing.config.ServerConfig;
import com.otectus.immersivesmithing.quality.QualityData;
import com.otectus.immersivesmithing.quality.RandomQuality;
import net.minecraft.util.RandomSource;

/**
 * Lightweight trades for the Armorer, Toolsmith and Weaponsmith. Fabric 26.2 port: villager trades are data on 26.2, so
 * the listings are JSON (data/immersive_smithing/villager_trade, added to the professions' trade tags); this class keeps
 * the quality roll the forged offers use.
 */
public final class SmithingVillagerTrades {
    public static void register() {
    }

    /** Two independent scores around 66 (sd 16): mostly Standard and Fine, Masterwork around 2%. */
    public static QualityData randomQuality(RandomSource random) {
        return RandomQuality.gaussian(random, ServerConfig.get(ServerConfig.ALLOW_FAULTY_VILLAGER_ITEMS));
    }

    private SmithingVillagerTrades() {}
}

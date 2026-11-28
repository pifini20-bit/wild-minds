package com.otectus.immersivesmithing;

import com.mojang.logging.LogUtils;
import com.otectus.immersivesmithing.event.CommonEvents;
import com.otectus.immersivesmithing.loot.ForgedLootModifier;
import com.otectus.immersivesmithing.network.ModNetwork;
import com.otectus.immersivesmithing.port.Port;
import com.otectus.immersivesmithing.quality.ProjectileEfficacy;
import com.otectus.immersivesmithing.quality.QualityHooks;
import com.otectus.immersivesmithing.registry.ModBlockEntities;
import com.otectus.immersivesmithing.registry.ModBlocks;
import com.otectus.immersivesmithing.registry.ModCreativeTabs;
import com.otectus.immersivesmithing.registry.ModItems;
import com.otectus.immersivesmithing.registry.ModParticles;
import com.otectus.immersivesmithing.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

/**
 * Immersive Smithing by Otectus (GPL-3.0), ported from Forge 1.20.1 to Fabric 26.2 and shipped inside Wild Minds (see
 * ports/immersive_smithing/LICENSE). The Forge-only pieces it relied on are in {@code com.otectus.immersivesmithing.port}.
 */
public class ImmersiveSmithing implements ModInitializer {
    public static final String MOD_ID = "immersive_smithing";
    public static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        ModBlocks.BLOCKS.register(null);
        ModItems.ITEMS.register(null);
        ModBlockEntities.BLOCK_ENTITIES.register(null);
        ModSounds.SOUNDS.register(null);
        ModParticles.PARTICLES.register(null);
        ModCreativeTabs.TABS.register(null);
        Port.PERSISTENT.identifier();
        ModNetwork.register();
        CommonEvents.register();
        QualityHooks.register();
        ProjectileEfficacy.register();
        ForgedLootModifier.register();
        com.otectus.immersivesmithing.compat.villager.SmithingVillagerTrades.register();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}

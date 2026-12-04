package pifini20bit.dominanceambitionbookofdragons.platform.fabric;

import net.minecraft.core.registries.BuiltInRegistries;
import pifini20bit.dominanceambitionbookofdragons.entity.data.RenamedIds;

import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.fml.ModContainer;
import com.wildminds.port.neoforged.fml.config.ModConfig;
import com.wildminds.port.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import pifini20bit.dominanceambitionbookofdragons.BookOfDragons;
import pifini20bit.dominanceambitionbookofdragons.block.ModBlocks;
import pifini20bit.dominanceambitionbookofdragons.block.entity.ModBlockEntities;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;
import pifini20bit.dominanceambitionbookofdragons.config.ModCommonConfig;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.effect.ModEffects;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;
import pifini20bit.dominanceambitionbookofdragons.inventory.ModMenuTypes;
import pifini20bit.dominanceambitionbookofdragons.item.ModCreativeModeTabs;
import pifini20bit.dominanceambitionbookofdragons.item.ModItems;
import pifini20bit.dominanceambitionbookofdragons.particle.ModParticles;
import pifini20bit.dominanceambitionbookofdragons.sound.ModSounds;
import pifini20bit.dominanceambitionbookofdragons.villager.ModVillagers;
import pifini20bit.dominanceambitionbookofdragons.worldgen.ModStructureProcessors;

/**
 * Dragons as a mod of the NeoForge shim's mod loading (Forge constructed BookOfDragonsForge): configs, the discovery
 * store on Fabric's attachments, its registers, the paralysis hooks, then BookOfDragons' own setup.
 */
public final class BookOfDragonsMod {
   public BookOfDragonsMod(IEventBus modBus, ModContainer container) {
      container.registerConfig(ModConfig.Type.CLIENT, ModClientConfig.SPEC, "dominanceambitionbookofdragons-client.toml");
      container.registerConfig(ModConfig.Type.COMMON, ModCommonConfig.SPEC, "dominanceambitionbookofdragons-common.toml");
      DiscoveryStore.install(DiscoveryAttachment::find);
      BookOfDragons.init();
      ModCreativeModeTabs.register();
      ModBlocks.register();
      ModItems.register();
      ModEntities.register();
      ModMenuTypes.register();
      ModSounds.register();
      ModParticles.register();
      ModVillagers.register();
      ModBlockEntities.register();
      ModStructureProcessors.register();
      ModEffects.register();
      ParalysisEvents.register();
      // Forge remapped the ids 1.4.2 renamed as a world loaded (MissingMappingsEvent); NeoForge's aliases do it here
      RenamedIds.ENTITIES.forEach((old, now) -> BuiltInRegistries.ENTITY_TYPE.addAlias(RenamedIds.id(old), RenamedIds.id(now)));
      RenamedIds.ITEMS.forEach((old, now) -> BuiltInRegistries.ITEM.addAlias(RenamedIds.id(old), RenamedIds.id(now)));
      modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(BookOfDragons::setup));
   }
}

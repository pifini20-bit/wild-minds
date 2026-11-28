package pifini20bit.dominanceambitionbookofdragons.platform.forge;

import com.wildminds.liveengine.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.MissingMappingsEvent.Mapping;
import pifini20bit.dominanceambitionbookofdragons.BookOfDragons;
import pifini20bit.dominanceambitionbookofdragons.block.ModBlocks;
import pifini20bit.dominanceambitionbookofdragons.block.entity.ModBlockEntities;
import pifini20bit.dominanceambitionbookofdragons.client.gui.config.DragonConfigScreen;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;
import pifini20bit.dominanceambitionbookofdragons.config.ModCommonConfig;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.effect.ModEffects;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;
import pifini20bit.dominanceambitionbookofdragons.entity.data.RenamedIds;
import pifini20bit.dominanceambitionbookofdragons.inventory.ModMenuTypes;
import pifini20bit.dominanceambitionbookofdragons.item.ModCreativeModeTabs;
import pifini20bit.dominanceambitionbookofdragons.item.ModItems;
import pifini20bit.dominanceambitionbookofdragons.particle.ModParticles;
import pifini20bit.dominanceambitionbookofdragons.sound.ModSounds;
import pifini20bit.dominanceambitionbookofdragons.villager.ModVillagers;
import pifini20bit.dominanceambitionbookofdragons.worldgen.ModStructureProcessors;

@Mod("dominanceambitionbookofdragons")
public final class BookOfDragonsForge {
   private static void remapRenamed(MissingMappingsEvent event) {
      for (Mapping<EntityType<?>> mapping : event.getMappings(Registries.ENTITY_TYPE, "dominanceambitionbookofdragons")) {
         String now = RenamedIds.ENTITIES.get(mapping.getKey().getPath());
         if (now != null) {
            mapping.remap((EntityType)ForgeRegistries.ENTITY_TYPES.getValue(RenamedIds.id(now)));
         }
      }

      for (Mapping<Item> mappingx : event.getMappings(Registries.ITEM, "dominanceambitionbookofdragons")) {
         String now = RenamedIds.ITEMS.get(mappingx.getKey().getPath());
         if (now != null) {
            mappingx.remap((Item)ForgeRegistries.ITEMS.getValue(RenamedIds.id(now)));
         }
      }
   }

   public BookOfDragonsForge(FMLJavaModLoadingContext context) {
      IEventBus modEventBus = context.getModEventBus();
      context.registerConfig(Type.CLIENT, ModClientConfig.SPEC, "dominanceambitionbookofdragons-client.toml");
      context.registerConfig(Type.COMMON, ModCommonConfig.SPEC, "dominanceambitionbookofdragons-common.toml");
      if (Services.platform().isClient()) {
         BookOfDragonsForge.ConfigScreen.register(context);
      }

      DiscoveryStore.install(DragonDiscoveryCapability::find);
      BookOfDragons.init();
      MinecraftForge.EVENT_BUS.addListener(BookOfDragonsForge::remapRenamed);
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
      ParalysisEventsForge.register();
      modEventBus.addListener(this::commonSetup);
   }

   private void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(BookOfDragons::setup);
   }

   private static final class ConfigScreen {
      static void register(FMLJavaModLoadingContext context) {
         context.registerExtensionPoint(ConfigScreenFactory.class, () -> new ConfigScreenFactory((mc, parentScreen) -> new DragonConfigScreen(parentScreen)));
      }
   }
}

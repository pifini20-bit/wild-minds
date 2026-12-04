package pifini20bit.dominanceambitionbookofdragons;

import java.util.Arrays;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.chassis.Notices;
import com.wildminds.liveengine.genetics.core.GeneticsSequenceBuffer;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.client.ClientServices.RendererSink;
import com.wildminds.liveengine.progression.LockedRecipes;
import com.wildminds.liveengine.roost.Roosts;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.DispenserBlock;
import org.slf4j.Logger;
import pifini20bit.dominanceambitionbookofdragons.advancement.ModAdvancementTriggers;
import pifini20bit.dominanceambitionbookofdragons.client.DragonStyles;
import pifini20bit.dominanceambitionbookofdragons.client.event.ClientEvents;
import pifini20bit.dominanceambitionbookofdragons.client.event.ClientForgeEvents;
import pifini20bit.dominanceambitionbookofdragons.client.event.CommandWheelInputHandler;
import pifini20bit.dominanceambitionbookofdragons.client.gui.riderpose.RiderPoseCommand;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.DeadlyNadderRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.GronckleRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.HideousZipplebackRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.HobgobblerRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.MonstrousNightmareRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.NightfuryRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.SkrillRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.SpeedStingerRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.TerribleTerrorRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.dragon.WhisperingDeathRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.misc.PlushRenderer;
import pifini20bit.dominanceambitionbookofdragons.client.render.projectile.SimpleProjectileRenderer;
import pifini20bit.dominanceambitionbookofdragons.config.DragonSettings;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryProvider;
import pifini20bit.dominanceambitionbookofdragons.discovery.BookFill;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.AskReading;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonChecks;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.GeneShuffle;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushKind;
import pifini20bit.dominanceambitionbookofdragons.entity.data.CompiledFolders;
import pifini20bit.dominanceambitionbookofdragons.entity.genetics.data.GeneticsSequenceData;
import pifini20bit.dominanceambitionbookofdragons.event.DragonDiscoveryEventHandler;
import pifini20bit.dominanceambitionbookofdragons.event.DrifterSpawnHandler;
import pifini20bit.dominanceambitionbookofdragons.event.ModEvents;
import pifini20bit.dominanceambitionbookofdragons.event.ModForgeEvents;
import pifini20bit.dominanceambitionbookofdragons.event.ServerForgeEvents;
import pifini20bit.dominanceambitionbookofdragons.item.custom.PlushItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.WhistleStable;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.Strip;
import pifini20bit.dominanceambitionbookofdragons.network.message.PinnedPlacesMessage;

public final class BookOfDragons {
   public static final String MOD_ID = "dominanceambitionbookofdragons";
   private static final Logger LOGGER = Logs.get();

   private BookOfDragons() {
   }

   public static void init() {
      SpeciesAssets.host("dominanceambitionbookofdragons", BookOfDragons.class);
      CompiledFolders.install();
      GeneticsSequenceBuffer.install(
         // 1.4.2 looked for /dominanceambitionbookofdragons.core, but its jar holds the container as /bookofdragons.core,
         // sealed under "bookofdragons", so the released jar never found its own assets; it is opened as it was sealed
         "dominanceambitionbookofdragons", "bookofdragons", GeneticsSequenceData.seed(), () -> BookOfDragons.class.getResourceAsStream("/bookofdragons.core")
      );
      Roosts.announce(ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "roost")));
      DragonSettings.install();
      Notices.sink(Strip::say);
      LOGGER.debug("Configuration system initialized successfully!");
      DragonChecks.register();
      DragonDiscoveryProvider.init();
      DragonDiscoveryEventHandler.init();
      DrifterSpawnHandler.init();
      PinnedPlacesMessage.init();
      ModEvents.init();
      ModForgeEvents.init();
      ServerForgeEvents.init();
      if (Services.platform().isClient()) {
         DragonStyles.install();
         BookOfDragons.ClientModEvents.clientInit();
         ClientEvents.ClientModBusEvents.clientInit();
         ClientForgeEvents.clientInit();
         CommandWheelInputHandler.clientInit();
         RiderPoseCommand.clientInit();
      }
   }

   public static void setup() {
      ControlNetwork.register();
      ModAdvancementTriggers.register();
      WhistleStable.init();
      AskReading.init();
      GeneShuffle.init();
      BookFill.init();

      for (Item item : BuiltInRegistries.ITEM) {
         if (item instanceof PlushItem) {
            DispenserBlock.registerBehavior(item, PlushItem.DISPENSE);
         }
      }

      LockedRecipes.lock(
         id -> id.getNamespace().equals("dominanceambitionbookofdragons") && Arrays.stream(PlushKind.values()).anyMatch(kind -> kind.id().equals(id.getPath()))
      );
   }

   public static class ClientModEvents {
      public static void clientInit() {
         com.wildminds.liveengine.platform.event.ClientEvents.ENTITY_RENDERERS.register(BookOfDragons.ClientModEvents::onRegisterRenderers);
      }

      public static void onRegisterRenderers(RendererSink event) {
         event.registerEntityRenderer((EntityType)ModEntities.NIGHTFURY.get(), NightfuryRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.DEADLYNADDER.get(), DeadlyNadderRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.MONSTROUSNIGHTMARE.get(), MonstrousNightmareRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.GRONCKLE.get(), GronckleRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.HIDEOUS_ZIPPLEBACK.get(), HideousZipplebackRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.SKRILL.get(), SkrillRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.WHISPERING_DEATH.get(), WhisperingDeathRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.TERRIBLE_TERROR.get(), TerribleTerrorRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.HOBGOBBLER.get(), HobgobblerRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.SPEED_STINGER.get(), SpeedStingerRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.SPIKE_PROJECTILE.get(), SimpleProjectileRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.PAINTBALL.get(), ThrownItemRenderer::new);
         event.registerEntityRenderer((EntityType)ModEntities.SHEEP_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.SHEEP));
         event.registerEntityRenderer((EntityType)ModEntities.FURY_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.FURY));
         event.registerEntityRenderer((EntityType)ModEntities.FISH_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.FISH));
         event.registerEntityRenderer((EntityType)ModEntities.STEAK_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.STEAK));
         event.registerEntityRenderer((EntityType)ModEntities.BALL_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.BALL));
         event.registerEntityRenderer((EntityType)ModEntities.TERROR_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.TERROR));
         event.registerEntityRenderer((EntityType)ModEntities.NIGHTMARE_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.NIGHTMARE));
         event.registerEntityRenderer((EntityType)ModEntities.SPEEDSTINGER_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.STINGER));
         event.registerEntityRenderer((EntityType)ModEntities.SKRILL_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.SKRILL));
         if (ModEntities.GHAST_PLUSH != null) {
            event.registerEntityRenderer((EntityType)ModEntities.GHAST_PLUSH.get(), context -> new PlushRenderer(context, PlushKind.GHAST));
         }
      }
   }
}

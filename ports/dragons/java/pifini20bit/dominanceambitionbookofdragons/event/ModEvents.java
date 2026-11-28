package pifini20bit.dominanceambitionbookofdragons.event;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import com.wildminds.liveengine.compat.Packs;
import com.wildminds.liveengine.genetics.core.GeneticsCoreProvider;
import com.wildminds.liveengine.network.DataSync;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.event.CommonEvents.ReloadListenerSink;
import com.wildminds.liveengine.platform.world.GameRegistrar.AttributeSink;
import com.wildminds.liveengine.platform.world.GameRegistrar.PackSourceSink;
import com.wildminds.liveengine.platform.world.GameRegistrar.SpawnPlacementSink;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.Pack.Position;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.slf4j.Logger;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.HooliganDrifterEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.DeadlynadderEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.GronckleEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.HideousZipplebackEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.HobgobblerEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.MonstrousnightmareEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.NightfuryEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.SkrillEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.SpeedStingerEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.TerribleTerrorEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.WhisperingDeathEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushSkins;
import pifini20bit.dominanceambitionbookofdragons.entity.data.PaintKinds;
import pifini20bit.dominanceambitionbookofdragons.entity.data.PartWounds;

public class ModEvents {
   private static final Logger LOGGER = Logs.get(ModEvents.class);
   private static final String GENETICS_PACKS_FOLDER = "BODGeneticsPacks";

   public static void init() {
      CommonEvents.PACK_SOURCES.register(ModEvents::onAddPackFinders);
      CommonEvents.RELOAD_LISTENERS.register((Consumer<ReloadListenerSink>)sink -> {
         sink.addListener(new PartWounds());
         sink.addListener(new PaintKinds());
         sink.addListener(new PlushSkins());
      });
      DataSync.register("dominanceambitionbookofdragons:plush_skins", PlushSkins::raw, PlushSkins::install);
      CommonEvents.ENTITY_ATTRIBUTES.register(ModEvents::entityAttributeEvent);
      CommonEvents.SPAWN_PLACEMENTS.register(ModEvents::registerSpawnPlacements);
   }

   public static void onAddPackFinders(PackSourceSink event) {
      Path packsDir = Services.platform().gameDir().resolve("BODGeneticsPacks");

      try {
         Files.createDirectories(packsDir);
      } catch (IOException var3) {
         LOGGER.error("[BookOfDragons] Could not create {} folder: {}", "BODGeneticsPacks", var3.getMessage());
         return;
      }

      PackType packType = event.getPackType();
      event.addRepositorySource(
         consumer -> {
            try {
               Packs.discover(
                  packsDir,
                  (packPath, supplier) -> {
                     String packId = "dragon_genetics:" + packPath.getFileName().toString();
                     Pack pack = Packs.create(
                        packId, Component.literal(packPath.getFileName().toString()), true, supplier, packType, Position.TOP, PackSource.DEFAULT
                     );
                     if (pack != null) {
                        consumer.accept(pack);
                        LOGGER.debug("[BookOfDragons] Registered genetics pack: {} ({})", packId, packType);
                     }
                  }
               );
            } catch (IOException var4) {
               LOGGER.error("[BookOfDragons] Error scanning {} folder: {}", "BODGeneticsPacks", var4.getMessage());
            }
         }
      );
      if (packType == PackType.CLIENT_RESOURCES) {
         event.addRepositorySource(consumer -> {
            Pack pack = GeneticsCoreProvider.pack("dominanceambitionbookofdragons");
            if (pack != null) {
               consumer.accept(pack);
            }
         });
      }
   }

   public static void entityAttributeEvent(AttributeSink event) {
      event.put((EntityType)ModEntities.NIGHTFURY.get(), NightfuryEntity.setAttributes().build());
      event.put((EntityType)ModEntities.DEADLYNADDER.get(), DeadlynadderEntity.setAttributes().build());
      event.put((EntityType)ModEntities.MONSTROUSNIGHTMARE.get(), MonstrousnightmareEntity.setAttributes().build());
      event.put((EntityType)ModEntities.GRONCKLE.get(), GronckleEntity.setAttributes().build());
      event.put((EntityType)ModEntities.HIDEOUS_ZIPPLEBACK.get(), HideousZipplebackEntity.setAttributes().build());
      event.put((EntityType)ModEntities.SKRILL.get(), SkrillEntity.setAttributes().build());
      event.put((EntityType)ModEntities.WHISPERING_DEATH.get(), WhisperingDeathEntity.setAttributes().build());
      event.put((EntityType)ModEntities.TERRIBLE_TERROR.get(), TerribleTerrorEntity.setAttributes().build());
      event.put((EntityType)ModEntities.HOBGOBBLER.get(), HobgobblerEntity.setAttributes().build());
      event.put((EntityType)ModEntities.SPEED_STINGER.get(), SpeedStingerEntity.setAttributes().build());
      event.put((EntityType)ModEntities.HOOLIGAN_DRIFTER.get(), HooliganDrifterEntity.createAttributes().build());
      event.put((EntityType)ModEntities.SHEEP_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      event.put((EntityType)ModEntities.FURY_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      event.put((EntityType)ModEntities.FISH_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      event.put((EntityType)ModEntities.STEAK_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      event.put((EntityType)ModEntities.BALL_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      event.put((EntityType)ModEntities.TERROR_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      event.put((EntityType)ModEntities.NIGHTMARE_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      event.put((EntityType)ModEntities.SPEEDSTINGER_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      event.put((EntityType)ModEntities.SKRILL_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      if (ModEntities.GHAST_PLUSH != null) {
         event.put((EntityType)ModEntities.GHAST_PLUSH.get(), LivingEntity.createLivingAttributes().build());
      }
   }

   public static void registerSpawnPlacements(SpawnPlacementSink event) {
      event.registerOnGround((EntityType)ModEntities.NIGHTFURY.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
      event.registerOnGround((EntityType)ModEntities.DEADLYNADDER.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
      event.registerOnGround((EntityType)ModEntities.MONSTROUSNIGHTMARE.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
      event.registerOnGround((EntityType)ModEntities.GRONCKLE.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
      event.registerOnGround((EntityType)ModEntities.HIDEOUS_ZIPPLEBACK.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
      event.registerOnGround((EntityType)ModEntities.WHISPERING_DEATH.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
      event.registerOnGround((EntityType)ModEntities.TERRIBLE_TERROR.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
      event.registerOnGround((EntityType)ModEntities.HOBGOBBLER.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
      event.registerOnGround((EntityType)ModEntities.SPEED_STINGER.get(), Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
   }
}

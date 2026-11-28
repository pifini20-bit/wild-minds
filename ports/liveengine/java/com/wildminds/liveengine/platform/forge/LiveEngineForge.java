package com.wildminds.liveengine.platform.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import com.wildminds.port.forge.common.MinecraftForge;
import com.wildminds.port.forge.eventbus.api.IEventBus;
import com.wildminds.port.forge.fml.common.Mod;
import com.wildminds.port.forge.fml.event.lifecycle.FMLCommonSetupEvent;
import com.wildminds.port.forge.fml.javafmlmod.FMLJavaModLoadingContext;
import com.wildminds.port.forge.registries.ForgeRegistries;
import com.wildminds.port.forge.registries.MissingMappingsEvent;
import com.wildminds.port.forge.registries.MissingMappingsEvent.Mapping;
import com.wildminds.liveengine.LiveEngine;
import com.wildminds.liveengine.attack.client.particle.FaunaParticles;
import com.wildminds.liveengine.body.effect.FaunaEffects;
import com.wildminds.liveengine.body.nav.noise.FaunaGameEvents;
import com.wildminds.liveengine.body.registry.FaunaEntities;

@Mod("liveengine")
public final class LiveEngineForge {
   public LiveEngineForge(FMLJavaModLoadingContext context) {
      IEventBus modEventBus = context.getModEventBus();
      FaunaEntities.register();
      FaunaParticles.register();
      FaunaEffects.register();
      FaunaGameEvents.register();
      MinecraftForge.EVENT_BUS.addListener(LiveEngineForge::remapFormer);
      modEventBus.addListener(this::commonSetup);
      LiveEngine.init();
   }

   private static void remapFormer(MissingMappingsEvent event) {
      for (Mapping<EntityType<?>> mapping : event.getMappings(Registries.ENTITY_TYPE, "liberanimalium")) {
         EntityType<?> now = (EntityType<?>)ForgeRegistries.ENTITY_TYPES
            .getValue(Identifier.fromNamespaceAndPath("liveengine", mapping.getKey().getPath()));
         if (now != null) {
            mapping.remap(now);
         }
      }

      for (Mapping<MobEffect> mappingx : event.getMappings(Registries.MOB_EFFECT, "liberanimalium")) {
         MobEffect now = (MobEffect)ForgeRegistries.MOB_EFFECTS
            .getValue(Identifier.fromNamespaceAndPath("liveengine", mappingx.getKey().getPath()));
         if (now != null) {
            mappingx.remap(now);
         }
      }
   }

   private void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(LiveEngine::setup);
   }
}

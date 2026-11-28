package com.wildminds.liveengine.platform.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.MissingMappingsEvent.Mapping;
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
            .getValue(ResourceLocation.fromNamespaceAndPath("liveengine", mapping.getKey().getPath()));
         if (now != null) {
            mapping.remap(now);
         }
      }

      for (Mapping<MobEffect> mappingx : event.getMappings(Registries.MOB_EFFECT, "liberanimalium")) {
         MobEffect now = (MobEffect)ForgeRegistries.MOB_EFFECTS
            .getValue(ResourceLocation.fromNamespaceAndPath("liveengine", mappingx.getKey().getPath()));
         if (now != null) {
            mappingx.remap(now);
         }
      }
   }

   private void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(LiveEngine::setup);
   }
}

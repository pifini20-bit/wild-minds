package com.wildminds.liveengine.platform.fabric;

import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import com.wildminds.liveengine.LiveEngine;
import com.wildminds.liveengine.attack.client.particle.FaunaParticles;
import com.wildminds.liveengine.body.effect.FaunaEffects;
import com.wildminds.liveengine.body.nav.noise.FaunaGameEvents;
import com.wildminds.liveengine.body.registry.FaunaEntities;

/**
 * The Live Engine as a mod of the NeoForge shim's mod loading (constructed by {@code Bootstrap} with its mod bus, as
 * Forge constructed {@code LiveEngineForge}): its registers fill at the shim's registry events.
 */
public final class LiveEngineMod {
   public LiveEngineMod(IEventBus modBus) {
      FaunaEntities.register();
      FaunaParticles.register();
      FaunaEffects.register();
      FaunaGameEvents.register();
      FabricCommonBridge.init(modBus);
      if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
         FabricClientBridge.init(modBus);
      }
      modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(LiveEngine::setup));
      LiveEngine.init();
   }
}

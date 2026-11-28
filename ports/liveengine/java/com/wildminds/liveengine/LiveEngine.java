package com.wildminds.liveengine;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;
import com.wildminds.liveengine.attack.AttackManager;
import com.wildminds.liveengine.attack.client.particle.AttackParticle;
import com.wildminds.liveengine.attack.client.particle.BreathPuffParticle;
import com.wildminds.liveengine.attack.client.particle.FaunaParticles;
import com.wildminds.liveengine.attack.client.render.ProjectileRenderer;
import com.wildminds.liveengine.attack.light.LightScribeEvents;
import com.wildminds.liveengine.body.BodyPlans;
import com.wildminds.liveengine.body.event.PartIndexEvents;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayLoader;
import com.wildminds.liveengine.body.grip.GripRules;
import com.wildminds.liveengine.body.physics.PhysicsSheetLoader;
import com.wildminds.liveengine.body.registry.FaunaEntities;
import com.wildminds.liveengine.chassis.PerchMemory;
import com.wildminds.liveengine.chassis.component.ranged.data.FaunaAttackManager;
import com.wildminds.liveengine.client.FaunaResourceReloadListener;
import com.wildminds.liveengine.client.FrameStages;
import com.wildminds.liveengine.client.LibraryClientEvents;
import com.wildminds.liveengine.debug.client.LegReachDebugRenderer;
import com.wildminds.liveengine.event.FaunaWorldEvents;
import com.wildminds.liveengine.event.PlayBow;
import com.wildminds.liveengine.fauna.api.SpeciesProfiles;
import com.wildminds.liveengine.fauna.core.MindSheet;
import com.wildminds.liveengine.fauna.core.PairSession;
import com.wildminds.liveengine.fauna.debug.FaunaPoseCommand;
import com.wildminds.liveengine.fauna.move.AsyncSolver;
import com.wildminds.liveengine.fauna.move.PocketQueue;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsJsonLoader;
import com.wildminds.liveengine.network.FaunaNetwork;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.render.BodyWatch;
import com.wildminds.liveengine.render.ChainWatch;
import com.wildminds.liveengine.render.gpu.FaunaShaders;
import com.wildminds.liveengine.render.gpu.SpeciesBatches;
import com.wildminds.liveengine.render.nametag.NametagSkinManager;
import com.wildminds.liveengine.render.vfx.SleepBubbleParticle;
import com.wildminds.liveengine.render.vfx.WaterSprayParticle;
import com.wildminds.liveengine.render.vfx.WingWashParticle;
import com.wildminds.liveengine.ride.client.RideClientEvents;
import com.wildminds.liveengine.ride.render.RideHandRenderer;
import com.wildminds.liveengine.ride.render.RiderPoseLoader;
import com.wildminds.liveengine.ride.touch.HandHold;
import com.wildminds.liveengine.ride.touch.TouchHandRenderer;
import com.wildminds.liveengine.sound.FaunaSoundLoader;
import com.wildminds.liveengine.spawn.FaunaSpawner;
import com.wildminds.liveengine.spawn.SpawnLog;
import com.wildminds.liveengine.spawn.SpawnRules;
import com.wildminds.liveengine.spawn.SpawnSettingsLoader;
import com.wildminds.liveengine.util.NavStats;
import com.wildminds.liveengine.util.PerfClock;
import com.wildminds.liveengine.variant.CreatureVariants;

public final class LiveEngine {
   public static final String MOD_ID = "liveengine";
   public static final String FORMER_ID = "liberanimalium";
   public static final Logger LOGGER = Logs.get();

   private LiveEngine() {
   }

   public static void init() {
      CommonEvents.SERVER_TICK_END.register(LiveEngine::onServerTick);
      CommonEvents.COMMANDS.register(LiveEngine::onRegisterCommands);
      CommonEvents.RELOAD_LISTENERS.register(LiveEngine::onAddReloadListeners);
      CommonEvents.SERVER_STOPPING.register(server -> {
         PairSession.clearAll();
         SpawnLog.clearAll();
      });
      CommonEvents.LEVEL_TICK_END.register(FaunaSpawner::onLevelTick);
      CommonEvents.LEVEL_TICK_END.register(PlayBow::onLevelTick);
      CommonEvents.PLAYER_LOGOUT.register(PlayBow::forget);
      boolean dev = !Services.platform().isProduction();
      LightScribeEvents.init();
      PartIndexEvents.init();
      FaunaWorldEvents.init();
      PerchMemory.init();
      if (Services.platform().isClient()) {
         FrameStages.clientInit();
         LibraryClientEvents.clientInit();
         if (dev) {
            LegReachDebugRenderer.clientInit();
         }

         LiveEngine.ClientModEvents.clientInit();
         LiveEngine.ClientPerf.clientInit();
         BodyWatch.clientInit();
         ChainWatch.clientInit();
         FaunaShaders.clientInit();
         SpeciesBatches.clientInit();
         RideClientEvents.clientInit();
         TouchHandRenderer.clientInit();
         HandHold.clientInit();
         RideHandRenderer.clientInit();
      }
   }

   public static void setup() {
      FaunaNetwork.register();
   }

   public static void onServerTick(MinecraftServer server) {
      AsyncSolver.drain();
      PocketQueue.tick();
      PerfClock.rollServer();
      NavStats.roll();
   }

   public static void onRegisterCommands(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
      FaunaPoseCommand.register(dispatcher);
   }

   public static void onAddReloadListeners(CommonEvents.ReloadListenerSink listeners) {
      listeners.addListener(new SpeciesGeneticsJsonLoader());
      listeners.addListener(new FaunaAttackManager());
      listeners.addListener(new AttackManager());
      listeners.addListener(new SpeciesProfiles());
      listeners.addListener(new PhysicsSheetLoader());
      listeners.addListener(new GripRules.Loader());
      listeners.addListener(new MindSheet.Loader());
      listeners.addListener(new SpeciesGameplayLoader());
      listeners.addListener((ResourceManagerReloadListener)manager -> BodyPlans.invalidate());
      listeners.addListener(new FaunaSoundLoader());
      listeners.addListener(new SpawnSettingsLoader());
      listeners.addListener(new SpawnRules());
      listeners.addListener(new CreatureVariants());
   }

   public static final class ClientModEvents {
      private ClientModEvents() {
      }

      public static void clientInit() {
         ClientEvents.CLIENT_RELOAD_LISTENERS.register(LiveEngine.ClientModEvents::onRegisterClientReloadListeners);
         ClientEvents.PARTICLE_PROVIDERS.register(LiveEngine.ClientModEvents::onRegisterParticleProviders);
         ClientEvents.ENTITY_RENDERERS.register(LiveEngine.ClientModEvents::onRegisterRenderers);
      }

      public static void onRegisterClientReloadListeners(ClientServices.ReloadListenerSink event) {
         event.registerReloadListener(new FaunaResourceReloadListener());
         event.registerReloadListener(new NametagSkinManager());
         event.registerReloadListener(new RiderPoseLoader());
      }

      public static void onRegisterParticleProviders(ClientServices.ParticleSink event) {
         event.registerSpriteSet((ParticleType)FaunaParticles.BREATH_PUFF.get(), BreathPuffParticle.Provider::new);
         event.registerSpriteSet(FaunaParticles.ATTACK_PARTICLE_TYPE.get(), AttackParticle.Provider::new);
         event.registerSpriteSet((ParticleType)FaunaParticles.WING_DUST.get(), WingWashParticle.DustProvider::new);
         event.registerSpriteSet((ParticleType)FaunaParticles.WING_DEBRIS.get(), WingWashParticle.DebrisProvider::new);
         event.registerSpriteSet((ParticleType)FaunaParticles.SLEEP_BUBBLE.get(), SleepBubbleParticle.Provider::new);
         event.registerSpriteSet((ParticleType)FaunaParticles.WATER_SPRAY.get(), WaterSprayParticle.Provider::new);
      }

      public static void onRegisterRenderers(ClientServices.RendererSink event) {
         event.registerEntityRenderer(FaunaEntities.ATTACK_PROJECTILE.get(), ProjectileRenderer::new);
      }
   }

   public static final class ClientPerf {
      private ClientPerf() {
      }

      public static void clientInit() {
         ClientEvents.CLIENT_TICK_END.register(LiveEngine.ClientPerf::onClientTick);
         ClientEvents.FRAME_START.register(LiveEngine.ClientPerf::onRenderTick);
      }

      public static void onClientTick() {
         PerfClock.rollClient();
      }

      public static void onRenderTick() {
         PerfClock.frame();
      }
   }
}

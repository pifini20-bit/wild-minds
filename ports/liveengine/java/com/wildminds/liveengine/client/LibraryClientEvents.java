package com.wildminds.liveengine.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import com.wildminds.liveengine.anim.rig.BlockChanges;
import com.wildminds.liveengine.anim.rig.RiggedBody;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.FaunaTick;
import com.wildminds.liveengine.genetics.client.GeneticsTextureCache;
import com.wildminds.liveengine.interop.ForeignWakes;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.event.RenderStage;
import com.wildminds.liveengine.platform.event.StageContext;
import com.wildminds.liveengine.render.DetachedBodies;
import com.wildminds.liveengine.render.FaunaProceduralAnimator;
import com.wildminds.liveengine.render.FaunaRenderer;
import com.wildminds.liveengine.render.RigLod;
import com.wildminds.liveengine.render.gpu.FaunaShaders;
import com.wildminds.liveengine.render.vfx.SwimWake;
import com.wildminds.liveengine.render.waves.FaunaWaveManager;
import com.wildminds.liveengine.render.waves.render.WaveRenderer;
import com.wildminds.liveengine.ride.client.SpeedLines;
import com.wildminds.liveengine.sound.client.SoundClientHelper;

public final class LibraryClientEvents {
   private static WaveRenderer waveRenderer;

   private LibraryClientEvents() {
   }

   public static void clientInit() {
      ClientEvents.CLIENT_TICK_END.register(LibraryClientEvents::onClientTick);
      FaunaTick.LIVING.register(LibraryClientEvents::onLivingTick);
      ClientEvents.RENDER_STAGE.register(LibraryClientEvents::onRenderLevelStage);
      CommonEvents.ENTITY_LEAVE.register(LibraryClientEvents::onEntityLeaveLevel);
      CommonEvents.CHUNK_LOAD.register(LibraryClientEvents::onChunkLoad);
      CommonEvents.CHUNK_UNLOAD.register(LibraryClientEvents::onChunkUnload);
      CommonEvents.LEVEL_UNLOAD.register(LibraryClientEvents::onLevelUnload);
   }

   public static void onClientTick() {
      FaunaWaveManager.getInstance().tick();
      DetachedBodies.sweep();
      ForeignWakes.look();
   }

   public static void onLivingTick(LivingEntity entity) {
      if (entity.level().isClientSide()) {
         if (entity instanceof FaunaBase body) {
            SoundClientHelper.tickAbilityLoopSound(body);
            SoundClientHelper.tickBreathSound(body);
         }
      }
   }

   public static void onRenderLevelStage(StageContext event) {
      if (event.getStage() == RenderStage.AFTER_TRANSLUCENT_BLOCKS && !FaunaShaders.shadowPass()) {
         if (waveRenderer == null) {
            waveRenderer = new WaveRenderer();
         }

         waveRenderer.render(event.getPoseStack(), event.getCamera());
      }

      if (event.getStage() == RenderStage.AFTER_PARTICLES) {
         SpeedLines.render(event);
      }
   }

   public static void onEntityLeaveLevel(Entity entity, Level level) {
      if (level.isClientSide() && entity instanceof FaunaBase body) {
         FaunaRenderer.onBodyRemoved(body);
         SwimWake.forget(body.getId());
         SoundClientHelper.onBodyRemoved(body);
      } else if (level.isClientSide() && entity instanceof RiggedBody) {
         FaunaProceduralAnimator.forget(entity.getId());
         RigLod.forget(entity.getId());
      }
   }

   public static void onChunkLoad(LevelAccessor level, ChunkAccess chunk) {
      if (level != null && level.isClientSide()) {
         BlockChanges.reset();
      }
   }

   public static void onChunkUnload(LevelAccessor level, ChunkAccess chunk) {
      if (level != null && level.isClientSide()) {
         BlockChanges.reset();
      }
   }

   public static void onLevelUnload(LevelAccessor level) {
      if (level.isClientSide()) {
         BlockChanges.reset();
         FaunaWaveManager.getInstance().reset();
         if (waveRenderer != null) {
            waveRenderer.cleanup();
            waveRenderer = null;
         }

         GeneticsTextureCache.INSTANCE.clear();
         FaunaProceduralAnimator.forgetAll();
      }
   }
}

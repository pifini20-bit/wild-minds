package com.wildminds.liveengine.sound.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import com.wildminds.liveengine.body.physics.PhysicsSheet;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.ranged.OmniAttackHandler;
import com.wildminds.liveengine.ride.client.CameraShakeUtil;
import com.wildminds.liveengine.sound.FaunaSoundHelper;
import com.wildminds.liveengine.sound.SoundConfig;
import com.wildminds.liveengine.sound.SoundEventKey;

public class SoundClientHelper {
   private static final Map<Integer, SoundInstance> activeDiveLoops = new HashMap<>();
   private static final Map<Integer, SoundInstance> activeDiveStarts = new HashMap<>();
   private static final ChannelVoice ABILITY = new ChannelVoice();
   private static final ChannelVoice BREATH = new ChannelVoice();

   public static void playOneShotSound(FaunaBase entity, SoundEvent sound, float volume) {
      playFollowing(entity, sound, volume, 1.0F);
   }

   public static void playFollowing(FaunaBase body, SoundEvent sound, float volume, float pitch) {
      Minecraft.getInstance().getSoundManager().play(new SoundClientHelper.FollowingVoice(body, sound, volume, pitch));
   }

   public static SoundConfig diveVoice(FaunaBase entity, String name) {
      SoundConfig config = FaunaSoundHelper.voice(entity, name);
      return config != null && config.sound() != null ? config : null;
   }

   public static void playDiveStartSound(FaunaBase entity, SoundEvent sound, float volume) {
      stopDiveStartSound(entity);
      EntityBoundSoundInstance instance = new EntityBoundSoundInstance(sound, SoundSource.HOSTILE, volume, 1.0F, entity, entity.getRandom().nextLong());
      Minecraft.getInstance().getSoundManager().play(instance);
      activeDiveStarts.put(entity.getId(), instance);
   }

   public static void startDiveLoopSound(FaunaBase entity, SoundEvent sound, float volume, final Supplier<Float> pitchRamp) {
      if (!isDiveLoopPlaying(entity)) {
         EntityBoundSoundInstance instance = new EntityBoundSoundInstance(sound, SoundSource.HOSTILE, volume, 1.0F, entity, entity.getRandom().nextLong()) {
            public void tick() {
               super.tick();
               if (pitchRamp != null) {
                  this.pitch = pitchRamp.get();
               }
            }

            public boolean isLooping() {
               return true;
            }
         };
         Minecraft.getInstance().getSoundManager().play(instance);
         activeDiveLoops.put(entity.getId(), instance);
      }
   }

   public static void stopDiveLoopSound(FaunaBase entity) {
      SoundInstance instance = activeDiveLoops.remove(entity.getId());
      if (instance != null) {
         Minecraft.getInstance().getSoundManager().stop(instance);
      }
   }

   public static void stopDiveStartSound(FaunaBase entity) {
      SoundInstance instance = activeDiveStarts.remove(entity.getId());
      if (instance != null) {
         Minecraft.getInstance().getSoundManager().stop(instance);
      }
   }

   public static boolean isDiveLoopPlaying(FaunaBase entity) {
      SoundInstance instance = activeDiveLoops.get(entity.getId());
      return instance != null && Minecraft.getInstance().getSoundManager().isActive(instance);
   }

   public static void tickAbilityLoopSound(FaunaBase entity) {
      ABILITY.tick(entity, entity.abilityLoopActive(), "ability_start", "ability_loop", true, "ability_end");
   }

   public static void tickBreathSound(FaunaBase entity) {
      OmniAttackHandler breath = entity.componentRegistry.get(OmniAttackHandler.class);
      boolean on = breath != null && breath.isBreathing();
      if (FaunaSoundHelper.voice(entity, "breath_loop") != null) {
         BREATH.tick(entity, on, "breath_start", "breath_loop", true, "breath_end");
      } else {
         BREATH.tick(entity, on, null, SoundEventKey.SHOOT.voiceName(), false, null);
      }
   }

   public static void onBodyRemoved(FaunaBase entity) {
      ABILITY.remove(entity);
      BREATH.remove(entity);
   }

   public static void handleRoarCameraShake(FaunaBase body) {
      Player localPlayer = Minecraft.getInstance().player;
      if (localPlayer != null) {
         double distance = body.distanceTo(localPlayer);
         double range = 16.0;
         if (!(distance > range)) {
            if (PhysicsSheet.loaded()) {
               float baseIntensity = PhysicsSheet.of(body).weight(body.getWeightClass()).cameraShake();
               float attenuation = 1.0F - (float)(distance / range);
               float intensity = baseIntensity * attenuation;
               if (intensity > 0.0F) {
                  CameraShakeUtil.startShake(intensity);
               }
            }
         }
      }
   }

   private static final class FollowingVoice extends AbstractTickableSoundInstance {
      private final FaunaBase body;

      FollowingVoice(FaunaBase body, SoundEvent sound, float volume, float pitch) {
         super(sound, body.getSoundSource(), SoundInstance.createUnseededRandom());
         this.body = body;
         this.volume = volume;
         this.pitch = pitch;
         this.follow();
      }

      public void tick() {
         if (!this.body.isRemoved()) {
            this.follow();
         }
      }

      private void follow() {
         this.x = this.body.getX();
         this.y = this.body.getY();
         this.z = this.body.getZ();
      }
   }
}

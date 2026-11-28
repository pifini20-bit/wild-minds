package com.wildminds.liveengine.anim.clip;

import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.ClipReader;
import com.wildminds.liveengine.anim.core.molang.Molang;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public abstract class ClipAnimator<T extends Entity> {
   private static final Molang.Variable LIFE_TIME = Molang.variable("query.life_time");
   private static final Molang.Variable FRAME_ALPHA = Molang.variable("query.frame_alpha");
   private static final Molang.Variable TIME_OF_DAY = Molang.variable("query.time_of_day");
   private static final Molang.Variable MOON_PHASE = Molang.variable("query.moon_phase");
   private static final Molang.Variable DAY = Molang.variable("query.day");
   private static final Molang.Variable TIME_STAMP = Molang.variable("query.time_stamp");
   private final ClipPlayer player = new ClipPlayer();
   private final double resetTicks;
   private Skeleton skeleton;
   private BoneMemory memory;
   private double animTime;
   private double lastRenderTick;
   private boolean wasPaused;
   private boolean started;

   protected ClipAnimator(double resetTicks) {
      this.resetTicks = resetTicks;
   }

   public ClipPlayer player() {
      return this.player;
   }

   public Skeleton skeleton() {
      return this.skeleton;
   }

   public BoneMemory memory() {
      return this.memory;
   }

   public void useRig(Rig rig) {
      if (rig == null) {
         this.skeleton = null;
         this.memory = null;
      } else if (this.skeleton == null || this.skeleton.rig() != rig) {
         this.skeleton = new Skeleton(rig);
         this.memory = new BoneMemory(this.skeleton);
      }
   }

   protected abstract ClipReader.ClipFile clips(T var1);

   public Clip clip(T entity, String name) {
      ClipReader.ClipFile file = this.clips(entity);
      return file == null ? null : file.clip(name);
   }

   public void animate(T entity, float partialTick) {
      this.tick();
      this.preAnimationSetup(entity, this.animTime, partialTick);
      if (this.skeleton != null && this.skeleton.rig().size() > 0) {
         this.memory.settle(this.animTime, this.resetTicks);
      }

      this.setCustomAnimations(entity, partialTick);
   }

   private void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      double now = Blaze3D.getTime() * 20.0;
      if (!this.started) {
         this.lastRenderTick = now;
         this.started = true;
      }

      if (minecraft.isPaused()) {
         this.wasPaused = true;
      } else {
         double delta = now - this.lastRenderTick;
         if (this.wasPaused) {
            this.wasPaused = false;
            delta = 0.0;
         }

         this.animTime += delta;
         this.lastRenderTick = now;
      }
   }

   public double animTime() {
      return this.animTime;
   }

   protected void preAnimationSetup(T entity, double animTime, float partialTick) {
      this.applyQueries(entity, animTime, partialTick);
      if (this.memory != null) {
         this.player.update(this.memory, animTime, voice -> this.voice(entity, voice));
      }
   }

   protected void applyQueries(T entity, double animTime, float partialTick) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         LIFE_TIME.set(animTime / 20.0);
         FRAME_ALPHA.set(partialTick);
         TIME_OF_DAY.set((float)level.getOverworldClockTime() / 24000.0F);
         MOON_PHASE.set((int) (level.getOverworldClockTime() / 24000L % 8L));
         DAY.set(Math.floorDiv(level.getOverworldClockTime(), 24000L));
         TIME_STAMP.set(level.getGameTime());
      }
   }

   protected void voice(T entity, String sound) {
   }

   protected void setCustomAnimations(T entity, float partialTick) {
   }
}

package com.wildminds.liveengine.chassis;

import com.wildminds.liveengine.anim.clip.ClipAnimator;
import com.wildminds.liveengine.anim.clip.ClipPlayer;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.ClipReader;
import com.wildminds.liveengine.anim.core.clip.Easing;
import com.wildminds.liveengine.anim.rig.Footing;
import com.wildminds.liveengine.anim.v2.LayerSpec;
import com.wildminds.liveengine.body.anim.DriveStage;
import com.wildminds.liveengine.body.anim.binding.AnimationBindingLoader;
import com.wildminds.liveengine.body.anim.binding.AnimationBindingTable;
import com.wildminds.liveengine.body.anim.data.BoneAccessCache;
import com.wildminds.liveengine.body.anim.data.GaitPhase;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.CompiledBodies;
import com.wildminds.liveengine.render.FaunaProceduralAnimator;
import com.wildminds.liveengine.render.PoseInterpolator;
import com.wildminds.liveengine.sound.FaunaSoundHelper;

public class FaunaAnimator<T extends FaunaBase> extends ClipAnimator<T> {
   private final String species;
   private final String bindingKey;
   private final int generation;
   public static final double BONE_RESET_TICKS = 10.0;
   private boolean masksClaimed;

   public static ClipPlayer playerOf(FaunaBase body) {
      FaunaAnimator<?> animator = body.getAnimatorOrNull();
      return animator != null ? animator.player() : null;
   }

   public FaunaAnimator(String species) {
      this(species, species, 0);
   }

   public FaunaAnimator(String species, String bindingKey, int generation) {
      super(10.0);
      this.species = species;
      this.bindingKey = bindingKey;
      this.generation = generation;
   }

   public String bindingKey() {
      return this.bindingKey;
   }

   public int generation() {
      return this.generation;
   }

   protected void applyQueries(T body, double animTime, float partialTicks) {
      super.applyQueries(body, animTime, partialTicks);
      BoneAccessCache cache = body.getBoneAccessCache();
      Footing foot = body.footing();
      double walked = Math.hypot(foot.x() - foot.groundOld().x, foot.z() - foot.groundOld().z);
      boolean climbs = body.isClimbing();
      GaitPhase.advance(
         cache, body.tickCount, GaitPhase.distance(climbs ? walked : body.getDeltaMovement().horizontalDistance(), climbs ? (float)walked : body.getHorizontalSpeed(), walked)
      );
   }

   protected void preAnimationSetup(T body, double animTime, float partialTicks) {
      this.applyQueries(body, animTime, partialTicks);
      if (body.getStateContext() != null) {
         body.getStateContext().getBindingResolver().frameWeights(body, PoseInterpolator.blended(body) ? 1.0F : partialTicks);
      }

      this.claimMasks(body);
      DriveStage.apply(body, this, this.skeleton(), this.memory(), partialTicks);
      if (this.memory() != null) {
         this.player().update(this.memory(), animTime, voice -> this.voice(body, voice));
      }
   }

   protected void voice(T body, String voice) {
      if (voice != null && !voice.isEmpty()) {
         FaunaSoundHelper.playLocal(body, voice);
      }
   }

   public void registerLayers() {
      AnimationBindingTable table = AnimationBindingLoader.get(this.bindingKey);

      for (LayerSpec layer : table.v2.layers()) {
         this.player().add(layer.name(), layer.transition(), easingOf(layer));
      }
   }

   public static Easing easingOf(LayerSpec layer) {
      String key = LayerSpec.easingKey(layer.easing());
      if (key == null) {
         return null;
      } else {
         Easing easing = Easing.named(key);
         if (easing == null) {
            Logs.get().warn("[FaunaAnimator] layer {} names an easing there is no curve for: {}", layer.name(), layer.easing());
         }

         return easing;
      }
   }

   private void claimMasks(T body) {
      if (!this.masksClaimed && this.skeleton() != null) {
         this.masksClaimed = true;
         AnimationBindingTable table = AnimationBindingLoader.get(this.bindingKey);
         if (!table.v2.layers().isEmpty()) {
            this.player().claim(table.v2.layers(), table::maskFor, this.skeleton().getBonesByName().keySet());
         }
      }
   }

   protected void setCustomAnimations(T body, float partialTicks) {
      FaunaProceduralAnimator.apply(body, partialTicks);
   }

   public Clip clipFor(FaunaBase body, String name) {
      ClipReader.ClipFile file = clipsOf(body);
      return file == null ? null : file.clip(name);
   }

   protected ClipReader.ClipFile clips(T body) {
      return clipsOf(body);
   }

   private static ClipReader.ClipFile clipsOf(FaunaBase body) {
      CompiledBodies.Body compiled = CompiledBodies.of(body.getId(), body.speciesId());
      return compiled == null ? null : compiled.compiled().clips();
   }
}

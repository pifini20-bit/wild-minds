package com.wildminds.liveengine.body.anim.binding;

import java.util.HashSet;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.ExpressionEventClient;
import com.wildminds.liveengine.anim.clip.ClipPlayer;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.Easing;
import com.wildminds.liveengine.anim.core.limb.LimbDef;
import com.wildminds.liveengine.anim.core.molang.AnimQueries;
import com.wildminds.liveengine.anim.mask.BoneMask;
import com.wildminds.liveengine.anim.v2.LayerDriver;
import com.wildminds.liveengine.anim.v2.LayerSpec;
import com.wildminds.liveengine.body.state.FaunaStateContext;
import com.wildminds.liveengine.body.state.TransportMode;
import com.wildminds.liveengine.chassis.FaunaAnimator;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.FaunaDispatcher;
import com.wildminds.liveengine.fauna.api.ExpressionKey;

public final class AnimationBindingResolver {
   private final LayerDriver driver = new LayerDriver();
   private TransportMode lastTransport = null;
   private StateSnapshot lastSnapshot;
   private boolean wasPlayingAbilityAnim = false;

   public void resolve(FaunaBase body, FaunaStateContext ctx, FaunaDispatcher dispatcher) {
      if (body.level().isClientSide() && dispatcher != null) {
         if (dispatcher.ready()) {
            AnimationBindingTable table = AnimationBindingLoader.get(body.animBindingKey());
            StateSnapshot snapshot = StateSnapshot.from(body);
            this.lastSnapshot = snapshot;
            String prefix = body.animClipPrefix();
            AnimationBindingResolver.Host host = new AnimationBindingResolver.Host(body, dispatcher);
            TransportMode currentTransport = snapshot.transport();
            boolean transportChanged = currentTransport != this.lastTransport;
            if (transportChanged && this.lastTransport != null) {
               this.driver.leave(this.lastTransport.name(), currentTransport.name(), table.v2, host);
            }

            if (transportChanged) {
               this.driver.woke();
            }

            AnimQueries.install(AnimSignals.queryKeys(), AnimSignals.enumChoices());
            AnimQueries.bind(snapshot);
            this.driver.drive(table.v2, snapshot, prefix, host);
            this.handleAbility(body);
            this.driver.ticked();
            this.lastTransport = currentTransport;
         }
      }
   }

   public void frameWeights(FaunaBase body, float partialTicks) {
      if (FaunaAnimator.playerOf(body) != null) {
         this.driver.frameWeights(partialTicks, new AnimationBindingResolver.Host(body, body.getDispatcher()));
      }
   }

   private void handleAbility(FaunaBase body) {
      boolean hasAbilityAnim = body.hasActiveAbilityAnimation();
      if (hasAbilityAnim && !this.wasPlayingAbilityAnim) {
         String animName = body.getActiveAbilityAnimation();
         if (animName != null && !animName.isEmpty()) {
            ExpressionEventClient.fireLocal(body, body.getId(), ExpressionKey.body(ExpressionKey.Body.ABILITY).key(), body.level().getGameTime());
         }

         this.wasPlayingAbilityAnim = true;
      } else if (!hasAbilityAnim && this.wasPlayingAbilityAnim) {
         this.wasPlayingAbilityAnim = false;
      }
   }

   public void interrupt(String layer, String fullClip, FaunaBase body) {
      this.driver.interrupt(layer, fullClip, new AnimationBindingResolver.Host(body, body.getDispatcher()));
   }

   public String getActiveClip(String layer) {
      return this.driver.activeClip(layer);
   }

   public boolean stepsAllowed() {
      return this.driver.stepsAllowed();
   }

   public boolean stepsMoving() {
      return this.driver.stepsMoving();
   }

   public Set<String> limbsOff() {
      return this.driver.limbsOff();
   }

   public boolean feetHeld() {
      return this.driver.feetHeld();
   }

   public StateSnapshot snapshot() {
      return this.lastSnapshot;
   }

   private record Host(FaunaBase body, FaunaDispatcher dispatcher) implements LayerDriver.Host {
      @Override
      public long tick() {
         return this.body.tickCount;
      }

      @Override
      public IntUnaryOperator random() {
         return this.body.getRandom()::nextInt;
      }

      @Override
      public boolean hasClip(String fullName) {
         return this.dispatcher != null && this.dispatcher.hasAnimation(fullName);
      }

      @Override
      public Clip clip(String fullName) {
         FaunaAnimator<?> animator = this.body.getAnimatorOrNull();
         return animator == null ? null : animator.clipFor(this.body, fullName);
      }

      @Override
      public ClipPlayer.Layer layer(String name) {
         ClipPlayer player = FaunaAnimator.playerOf(this.body);
         return player == null ? null : player.layer(name);
      }

      @Override
      public void cancel(String layer) {
         if (this.dispatcher != null) {
            this.dispatcher.cancelSlot(layer);
         }
      }

      @Override
      public float speedRead(String layer, float fallback) {
         return this.body.getBoneAccessCache().getSmoothedSpeedFactor(layer, fallback);
      }

      @Override
      public void speedWritten(String layer, float rate) {
         this.body.getBoneAccessCache().setSmoothedSpeedFactor(layer, rate);
      }

      @Override
      public void weightWritten(String layer, float weight) {
         this.body.getBoneAccessCache().setSmoothedRotation(layer, new Vec3(weight, 0.0, 0.0));
      }

      @Override
      public void fire(String eventKey) {
         ExpressionEventClient.fireLocal(this.body, this.body.getId(), eventKey, this.body.level().getGameTime());
      }

      @Override
      public Easing easing(LayerSpec layer) {
         return FaunaAnimator.easingOf(layer);
      }

      @Override
      public boolean movesSteppingLegs(String layer, String fullClip) {
         if (this.dispatcher == null) {
            return false;
         } else {
            AnimationBindingTable table = AnimationBindingLoader.get(this.body.animBindingKey());
            if (table.steps.limbs.isEmpty()) {
               return false;
            } else {
               BoneMask mask = table.maskFor(layer);
               Set<String> legs = new HashSet<>();

               for (LimbDef limb : table.steps.limbs) {
                  legs.add(limb.root());
                  legs.add(limb.mid());
                  legs.add(limb.foot());
                  if (limb.knee() != null) {
                     legs.add(limb.knee());
                  }
               }

               return this.dispatcher.clipKeys(fullClip, bone -> legs.contains(bone) && mask.allows(bone));
            }
         }
      }
   }
}

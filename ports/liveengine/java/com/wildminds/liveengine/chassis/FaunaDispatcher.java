package com.wildminds.liveengine.chassis;

import java.util.Random;
import java.util.function.Predicate;
import com.wildminds.liveengine.anim.clip.ClipPlayer;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.Track;
import com.wildminds.liveengine.fauna.api.ExpressionKey;
import com.wildminds.liveengine.fauna.api.PoseFlag;

public class FaunaDispatcher {
   private final FaunaBase body;
   private int blinkTimer = 100 + new Random().nextInt(301);

   public FaunaDispatcher(FaunaBase body) {
      this.body = body;
   }

   public void cancelSlot(String controllerName) {
      ClipPlayer player = FaunaAnimator.playerOf(this.body);
      ClipPlayer.Layer layer = player == null ? null : player.layer(controllerName);
      if (layer != null) {
         layer.cancel();
      }
   }

   public boolean hasAnimation(String fullClipName) {
      FaunaAnimator<?> animator = this.body.getAnimatorOrNull();
      return animator != null && animator.clipFor(this.body, fullClipName) != null;
   }

   public boolean clipKeys(String fullClipName, Predicate<String> bone) {
      FaunaAnimator<?> animator = this.body.getAnimatorOrNull();
      if (animator == null) {
         return false;
      } else {
         Clip clip = animator.clipFor(this.body, fullClipName);
         if (clip == null) {
            return false;
         } else {
            for (Track track : clip.tracks()) {
               if (bone.test(track.bone())) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   public boolean ready() {
      return this.body.getAnimatorOrNull() != null;
   }

   public void tickBlink() {
      if (!this.body.level().isClientSide()) {
         if (this.blinkTimer > 0) {
            this.blinkTimer--;
         } else {
            this.blinkTimer = 100 + this.body.getRandom().nextInt(301);
            if (!this.body.hasFaunaPose(PoseFlag.SLEEPING) && !this.body.getSyncedIsIncapacitated()) {
               this.body.express(ExpressionKey.body(ExpressionKey.Body.BLINK));
            }
         }
      }
   }
}

package com.wildminds.liveengine.anim.core.wings;

import com.wildminds.liveengine.anim.core.limb.Ease;
import com.wildminds.liveengine.anim.core.math.GameMath;
import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.RigWrite;

public final class WingsStage {
   public static final float UPSIDE_DOWN_DEGREES = 140.0F;
   private static final float ROLL_SHARE = 0.65F;
   private static final float BANK_SHARE = 0.75F;
   private static final double IN_TICKS = 6.0;
   private static final double OUT_TICKS = 12.0;
   private static final double SHAPE_TICKS = 6.0;
   private static final double DODGE_TICKS = 3.0;
   private static final double SMOOTH_TICKS = 2.5;
   private static final double MAX_STEP_TICKS = 4.0;

   private WingsStage() {
   }

   public static void solve(WingsStage.Body body, WingsStage.State s, RigWrite write, String left, String right, float partialTick) {
      double now = body.tick() + partialTick;
      double dt = Double.isNaN(s.time) ? 0.0 : GameMath.clamp(now - s.time, 0.0, 4.0);
      s.time = now;
      boolean rolling = body.rolling();
      boolean gliding = body.gliding();
      boolean allowed = gliding && (rolling || body.bankCountered());
      double gate = allowed ? body.glideShare() : 0.0;
      s.glide = Ease.step(s.glide, gate, Ease.lag(dt, 2.5), dt / 6.0, dt / 12.0);
      s.shape = Ease.step(s.shape, rolling ? 1.0 : 0.0, 1.0, dt / 6.0, dt / 6.0);
      s.dodge = Ease.step(s.dodge, body.rollingOver() ? 1.0 : 0.0, 1.0, dt / 3.0, dt / 3.0);
      float roll = body.roll(partialTick);
      double fade = s.glide
         * (1.0 - s.dodge)
         * invertedFade(roll)
         * (1.0 - GameMath.clamp(body.diveShare() * 2.0F, 0.0F, 1.0F))
         * (body.divingHard() ? 0.0 : 1.0);
      double rightTarget = (Math.max(0.0F, roll) * 0.65F * s.shape - Math.min(0.0F, roll) * 0.75F * (1.0 - s.shape)) * fade;
      double leftTarget = (Math.min(0.0F, roll) * 0.65F * s.shape - Math.max(0.0F, roll) * 0.75F * (1.0 - s.shape)) * fade;
      s.left = Ease.step(s.left, leftTarget, Ease.lag(dt, 2.5), dt / 6.0, dt / 6.0);
      s.right = Ease.step(s.right, rightTarget, Ease.lag(dt, 2.5), dt / 6.0, dt / 6.0);
      if (left != null && s.left != 0.0) {
         write.add(left, BoneAxis.ROT_Z, (float)s.left);
      }

      if (right != null && s.right != 0.0) {
         write.add(right, BoneAxis.ROT_Z, (float)s.right);
      }
   }

   static float invertedFade(float rollRadians) {
      float degrees = Math.abs(rollRadians) * (180.0F / (float)Math.PI);
      float t = GameMath.clamp((degrees - 90.0F) / 50.0F, 0.0F, 1.0F);
      return 1.0F - t * t * (3.0F - 2.0F * t);
   }

   public interface Body {
      int tick();

      boolean rolling();

      boolean gliding();

      boolean bankCountered();

      double glideShare();

      boolean rollingOver();

      float roll(float var1);

      float diveShare();

      boolean divingHard();
   }

   public static final class State {
      double time = Double.NaN;
      double glide;
      double shape;
      double dodge;
      double left;
      double right;
   }
}

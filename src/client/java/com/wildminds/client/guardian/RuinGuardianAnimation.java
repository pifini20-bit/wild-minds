package com.wildminds.client.guardian;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

/**
 * The ruin guardian's motion, keyed by hand (degrees; positions in pixels, up positive). Signs: a positive x turns the
 * body and head forward and down and swings a leg back; a negative x raises an arm forward; a positive z swings a hanging
 * right arm out (and a raised one in), the left arm the other way.
 */
public final class RuinGuardianAnimation {
   private static final AnimationChannel.Interpolation SMOOTH = AnimationChannel.Interpolations.CATMULLROM;

   private RuinGuardianAnimation() {
   }

   static Keyframe rot(float t, float x, float y, float z) {
      return new Keyframe(t, KeyframeAnimations.degreeVec(x, y, z), SMOOTH);
   }

   static Keyframe pos(float t, float x, float y, float z) {
      return new Keyframe(t, KeyframeAnimations.posVec(x, y, z), SMOOTH);
   }

   static AnimationChannel rotation(Keyframe... k) {
      return new AnimationChannel(AnimationChannel.Targets.ROTATION, k);
   }

   static AnimationChannel position(Keyframe... k) {
      return new AnimationChannel(AnimationChannel.Targets.POSITION, k);
   }

   // the kneeling statue, a vigil: torso upright, head bowed, the right knee down with that fist planted beside it, the left
   // foot forward with the left fist resting over its knee. Upright, its stone faces the light and its head and the
   // column on its back rise over the horizon
   static final float ROOT_Y = -8.0F;

   public static final AnimationDefinition DORMANT = AnimationDefinition.Builder.withLength(1.0F).looping()
      .addAnimation("root", position(pos(0.0F, 0, ROOT_Y, 0), pos(1.0F, 0, ROOT_Y, 0)))
      .addAnimation("right_leg", rotation(rot(0.0F, 72, 0, 0), rot(1.0F, 72, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, -60, 0, 0), rot(1.0F, -60, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 8, -4, 2), rot(1.0F, 8, -4, 2)))
      .addAnimation("head", rotation(rot(0.0F, 34, 6, 0), rot(1.0F, 34, 6, 0)))
      .addAnimation("right_arm", rotation(rot(0.0F, -8, 0, 4), rot(1.0F, -8, 0, 4)))
      .addAnimation("left_arm", rotation(rot(0.0F, -28, 0, 8), rot(1.0F, -28, 0, 8)))
      .build();

   /**
    * Rising (2 s): a dip; the head lifts first (by 0.35 s); it loads its weight forward onto both fists, shoulders sinking
    * (0.35 to 0.6 s); it pushes up, the legs taking it and the fists leaving the ground last (0.6 to 1.2 s); it rears back,
    * chest arched and chin up, the arms trailing the spine and held at the top (1.2 to 1.55 s); then it settles, the arms
    * swinging past rest and back, a sink at the knees (to 2 s).
    */
   public static final AnimationDefinition WAKE = AnimationDefinition.Builder.withLength(2.0F)
      .addAnimation("root", position(pos(0.0F, 0, ROOT_Y, 0), pos(0.1F, 0, ROOT_Y - 0.5F, 0), pos(0.35F, 0, ROOT_Y - 0.3F, 0),
         pos(0.5F, 0, ROOT_Y - 0.8F, 0), pos(0.6F, 0, ROOT_Y - 0.6F, 0), pos(0.75F, 0, -6.5F, 0), pos(0.9F, 0, -4, 0), pos(1.05F, 0, -1.8F, 0),
         pos(1.2F, 0, 0, 0), pos(1.35F, 0, 1, 0), pos(1.55F, 0, 1, 0), pos(1.7F, 0, -0.6F, 0), pos(1.85F, 0, -1.4F, 0), pos(2.0F, 0, 0, 0)))
      .addAnimation("right_leg", rotation(rot(0.0F, 72, 0, 0), rot(0.1F, 73, 0, 0), rot(0.5F, 74, 0, 0), rot(0.6F, 72, 0, 0), rot(0.75F, 56, 0, 0),
         rot(0.9F, 34, 0, 0), rot(1.05F, 14, 0, 0), rot(1.2F, 2, 0, 0), rot(1.35F, -2, 0, 0), rot(1.55F, -2, 0, 0), rot(1.7F, 2, 0, 0),
         rot(1.85F, 4, 0, 0), rot(2.0F, 0, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, -60, 0, 0), rot(0.1F, -61, 0, 0), rot(0.5F, -58, 0, 0), rot(0.6F, -54, 0, 0),
         rot(0.75F, -40, 0, 0), rot(0.9F, -24, 0, 0), rot(1.05F, -10, 0, 0), rot(1.2F, -2, 0, 0), rot(1.35F, -2, 0, 0), rot(1.55F, -2, 0, 0),
         rot(1.7F, 2, 0, 0), rot(1.85F, 3, 0, 0), rot(2.0F, 0, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 8, -4, 2), rot(0.1F, 10, -4, 2), rot(0.35F, 12, -3, 2), rot(0.5F, 26, -2, 1), rot(0.6F, 28, -1, 0),
         rot(0.75F, 24, 0, -1), rot(0.9F, 16, 0, -2), rot(1.05F, 6, 0, -3), rot(1.2F, -8, 0, -4), rot(1.35F, -20, 0, -4), rot(1.55F, -21, 0, -4),
         rot(1.7F, 4, 0, -1), rot(1.85F, -1, 0, 0), rot(2.0F, 0, 0, 0)))
      .addAnimation("head", rotation(rot(0.0F, 34, 6, 0), rot(0.1F, 36, 6, 0), rot(0.35F, -6, 3, 0), rot(0.5F, -18, 2, 0), rot(0.6F, -22, 1, 0),
         rot(0.75F, -20, 0, 0), rot(0.9F, -14, 0, 0), rot(1.05F, -8, 0, 0), rot(1.2F, -10, 0, 0), rot(1.35F, -18, 0, 0), rot(1.55F, -18, 0, 0),
         rot(1.7F, -2, 0, 0), rot(1.85F, 2, 0, 0), rot(2.0F, 0, 0, 0)))
      .addAnimation("right_arm", rotation(rot(0.0F, -8, 0, 4), rot(0.35F, -10, 0, 4), rot(0.5F, -24, 0, 6), rot(0.6F, -30, 0, 6),
         rot(0.75F, -26, 0, 6), rot(0.9F, -14, 0, 6), rot(1.05F, -40, 0, 4), rot(1.2F, -110, 0, -8), rot(1.35F, -158, 0, -18),
         rot(1.5F, -164, 0, -20), rot(1.6F, -120, 0, -6), rot(1.72F, -24, 0, 4), rot(1.85F, 12, 0, 5), rot(2.0F, 0, 0, 0)))
      .addAnimation("left_arm", rotation(rot(0.0F, -28, 0, 8), rot(0.35F, -30, 0, 8), rot(0.5F, -36, 0, 4), rot(0.6F, -38, 0, 2),
         rot(0.75F, -30, 0, -4), rot(0.9F, -16, 0, -8), rot(1.05F, -34, 0, -6), rot(1.2F, -96, 0, 10), rot(1.38F, -124, 0, 22),
         rot(1.52F, -130, 0, 26), rot(1.62F, -96, 0, 8), rot(1.75F, -20, 0, -4), rot(1.88F, 10, 0, -4), rot(2.0F, 0, 0, 0)))
      .build();

   public static final AnimationDefinition WALK = AnimationDefinition.Builder.withLength(1.6F).looping()
      .addAnimation("right_leg", rotation(rot(0.0F, 24, 0, 0), rot(0.4F, 0, 0, 0), rot(0.8F, -24, 0, 0), rot(1.2F, 0, 0, 0), rot(1.6F, 24, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, -24, 0, 0), rot(0.4F, 0, 0, 0), rot(0.8F, 24, 0, 0), rot(1.2F, 0, 0, 0), rot(1.6F, -24, 0, 0)))
      .addAnimation("right_arm", rotation(rot(0.0F, -16, 0, 4), rot(0.8F, 16, 0, 4), rot(1.6F, -16, 0, 4)))
      .addAnimation("left_arm", rotation(rot(0.0F, 16, 0, -4), rot(0.8F, -16, 0, -4), rot(1.6F, 16, 0, -4)))
      .addAnimation("body", rotation(rot(0.0F, 4, 0, 3), rot(0.4F, 4, 0, 0), rot(0.8F, 4, 0, -3), rot(1.2F, 4, 0, 0), rot(1.6F, 4, 0, 3)))
      .addAnimation("root", position(pos(0.0F, 0, 0, 0), pos(0.4F, 0, -1, 0), pos(0.8F, 0, 0, 0), pos(1.2F, 0, -1, 0), pos(1.6F, 0, 0, 0)))
      .build();

   /**
    * The slam (1.1 s; the fists land at 0.6 s, RuinGuardian.ATTACK_HIT): the arms leave rest slowly and rise out through
    * the sides (never at whoever it faces), the right a tick ahead; the fists meet high over the head, the chest arched
    * back, chin up, risen onto its toes; a hold; the whip down, torso driving forward, a stride into it; the contact held
    * (0.6 to 0.75 s); the fists dragged up out of the ground; easing back to rest.
    */
   public static final AnimationDefinition SLAM = AnimationDefinition.Builder.withLength(1.1F)
      .addAnimation("right_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.08F, -12, 8, 6), rot(0.2F, -70, 55, 14), rot(0.32F, -168, 14, 22),
         rot(0.45F, -182, 0, 24), rot(0.6F, -30, 0, 8), rot(0.75F, -34, 0, 8), rot(0.95F, -18, 0, 6), rot(1.1F, 0, 0, 0)))
      .addAnimation("left_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.1F, -10, -8, -6), rot(0.22F, -66, -55, -14), rot(0.34F, -166, -14, -22),
         rot(0.46F, -180, 0, -24), rot(0.6F, -32, 0, -8), rot(0.76F, -36, 0, -8), rot(0.96F, -20, 0, -6), rot(1.1F, 0, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, -4, 0, 0), rot(0.32F, -16, 0, -3), rot(0.45F, -18, 0, -3), rot(0.6F, 22, 0, 2),
         rot(0.75F, 22, 0, 2), rot(0.9F, 12, 0, 1), rot(1.1F, 0, 0, 0)))
      .addAnimation("head", rotation(rot(0.0F, 0, 0, 0), rot(0.32F, -10, 0, 0), rot(0.45F, -12, 0, 0), rot(0.6F, -12, 0, 0), rot(0.75F, -10, 0, 0),
         rot(0.95F, -4, 0, 0), rot(1.1F, 0, 0, 0)))
      .addAnimation("root", position(pos(0.0F, 0, 0, 0), pos(0.32F, 0, 1.5F, 0), pos(0.45F, 0, 1.5F, 0), pos(0.6F, 0, -2.5F, 0),
         pos(0.75F, 0, -2.5F, 0), pos(0.9F, 0, -1, 0), pos(1.1F, 0, 0, 0)))
      .addAnimation("right_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.32F, 3, 0, 0), rot(0.45F, 3, 0, 0), rot(0.6F, -16, 0, 0), rot(0.75F, -16, 0, 0),
         rot(0.9F, -8, 0, 0), rot(1.1F, 0, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.32F, -2, 0, 0), rot(0.45F, -2, 0, 0), rot(0.6F, 12, 0, 0), rot(0.75F, 12, 0, 0),
         rot(0.9F, 6, 0, 0), rot(1.1F, 0, 0, 0)))
      .build();

   /**
    * The fall (1.8 s, RuinGuardian.DEATH_TICKS): the death blow jolts it back, head snapping up, arms flaring, the eyes
    * flickering (to 0.12 s); it hangs, sagging, trembling (to 0.45 s); the knees give, faster and faster, and hit (0.7 s), a
    * squash; it topples, faster and faster, head first, the arms trailing and flung out ahead as it hits face down
    * (1.05 s); a rebound; it settles a little into the ground as it crumbles, and lies at rest (from 1.6 s).
    */
   public static final AnimationDefinition FALL = AnimationDefinition.Builder.withLength(1.8F)
      .addAnimation("root", position(pos(0.0F, 0, 0, 0), pos(0.05F, 0, 0.5F, 0), pos(0.15F, 0, 0, 0), pos(0.45F, 0, -0.5F, 0), pos(0.55F, 0, -2, 0),
         pos(0.63F, 0, -6, 0), pos(0.7F, 0, -10.5F, 0), pos(0.76F, 0, -9.6F, 0), pos(0.82F, 0, -10, 0), pos(0.9F, 0, -10.5F, -1),
         pos(0.98F, 0, -11.5F, -2), pos(1.05F, 0, -12.5F, -3), pos(1.1F, 0, -12, -3), pos(1.18F, 0, -12.5F, -3), pos(1.6F, 0, -14, -3),
         pos(1.8F, 0, -14, -3)))
      .addAnimation("right_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.45F, 0, 0, 0), rot(0.55F, 12, 0, 0), rot(0.63F, 38, 0, 0), rot(0.7F, 72, 0, 0),
         rot(0.82F, 72, 0, 0), rot(0.95F, 80, 0, 0), rot(1.05F, 88, 0, 0), rot(1.8F, 88, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.48F, 0, 0, 0), rot(0.58F, 14, 0, 0), rot(0.66F, 42, 0, 0), rot(0.72F, 72, 0, 0),
         rot(0.84F, 72, 0, 0), rot(0.97F, 80, 0, 0), rot(1.07F, 88, 0, 0), rot(1.8F, 88, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 0, 0, 0), rot(0.05F, -8, 0, 3), rot(0.15F, 6, 0, -2), rot(0.25F, 9, 0, 2), rot(0.32F, 8, 0, -2),
         rot(0.39F, 11, 0, 2), rot(0.45F, 12, 0, 0), rot(0.7F, 20, 0, -2), rot(0.76F, 14, 0, -2), rot(0.82F, 18, 0, -4), rot(0.9F, 34, 0, -6),
         rot(0.98F, 58, 0, -8), rot(1.05F, 88, 0, -8), rot(1.1F, 80, 0, -8), rot(1.18F, 88, 0, -8), rot(1.8F, 88, 0, -8)))
      .addAnimation("head", rotation(rot(0.0F, 0, 0, 0), rot(0.05F, -24, 0, 6), rot(0.2F, 14, 0, 0), rot(0.45F, 24, 4, 0), rot(0.7F, 14, 10, 0),
         rot(0.82F, 22, 14, 0), rot(0.95F, 30, 18, 0), rot(1.05F, 6, 20, 0), rot(1.12F, 10, 20, 0), rot(1.8F, 8, 20, 0)))
      .addAnimation("right_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.05F, -14, 0, 16), rot(0.2F, -4, 0, 10), rot(0.45F, -4, 0, 10),
         rot(0.7F, -16, 0, 26), rot(0.82F, -14, 0, 28), rot(0.9F, -58, 0, 24), rot(0.98F, -100, 0, 6), rot(1.05F, -150, 0, -14),
         rot(1.12F, -170, 0, -28), rot(1.8F, -170, 0, -28)))
      .addAnimation("left_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.05F, -12, 0, -14), rot(0.2F, -4, 0, -9), rot(0.45F, -4, 0, -9),
         rot(0.72F, -14, 0, -26), rot(0.84F, -12, 0, -28), rot(0.92F, -56, 0, -24), rot(1.0F, -104, 0, -6), rot(1.07F, -152, 0, 14),
         rot(1.14F, -168, 0, 26), rot(1.8F, -168, 0, 26)))
      .build();
}

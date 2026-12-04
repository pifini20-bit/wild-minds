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

   static Keyframe size(float t, float s) {
      return new Keyframe(t, KeyframeAnimations.scaleVec(s, s, s), SMOOTH);
   }

   static AnimationChannel scale(Keyframe... k) {
      return new AnimationChannel(AnimationChannel.Targets.SCALE, k);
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
    * Rising (2.5 s, RuinGuardian.WAKE_TICKS): stillness; the head lifts on its own, the eyes flickering on (0.15 to 0.5 s);
    * it loads its weight forward onto both fists, shoulders sinking (to 0.85 s); it pushes up, eased, the legs taking it and
    * the fists leaving the ground last (to 1.55 s); it rears back, chest out, chin up, risen onto its toes, the arms up
    * and back, and holds there (1.7 to 2 s); then it settles, the arms swinging past rest and back, a sink at the knees.
    */
   public static final AnimationDefinition WAKE = AnimationDefinition.Builder.withLength(2.5F)
      .addAnimation("root", position(pos(0.0F, 0, ROOT_Y, 0), pos(0.15F, 0, ROOT_Y - 0.3F, 0), pos(0.5F, 0, ROOT_Y - 0.3F, 0),
         pos(0.7F, 0, ROOT_Y - 0.9F, 0), pos(0.85F, 0, ROOT_Y - 1.1F, 0), pos(0.95F, 0, ROOT_Y - 0.8F, 0), pos(1.1F, 0, -6.6F, 0),
         pos(1.25F, 0, -4.4F, 0), pos(1.4F, 0, -2.0F, 0), pos(1.55F, 0, -0.4F, 0), pos(1.65F, 0, 0.6F, 0), pos(1.8F, 0, 1.0F, 0),
         pos(2.0F, 0, 1.0F, 0), pos(2.15F, 0, -0.8F, 0), pos(2.3F, 0, -1.3F, 0), pos(2.5F, 0, 0, 0)))
      .addAnimation("right_leg", rotation(rot(0.0F, 72, 0, 0), rot(0.5F, 72, 0, 0), rot(0.85F, 74, 0, 0), rot(0.95F, 72, 0, 0), rot(1.1F, 56, 0, 0),
         rot(1.25F, 36, 0, 0), rot(1.4F, 16, 0, 0), rot(1.55F, 4, 0, 0), rot(1.65F, -2, 0, 0), rot(2.0F, -2, 0, 0), rot(2.15F, 2, 0, 0),
         rot(2.3F, 4, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, -60, 0, 0), rot(0.5F, -60, 0, 0), rot(0.85F, -57, 0, 0), rot(0.95F, -54, 0, 0),
         rot(1.1F, -42, 0, 0), rot(1.25F, -27, 0, 0), rot(1.4F, -12, 0, 0), rot(1.55F, -3, 0, 0), rot(1.65F, -2, 0, 0), rot(2.0F, -2, 0, 0),
         rot(2.15F, 2, 0, 0), rot(2.3F, 3, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 8, -4, 2), rot(0.15F, 8, -4, 2), rot(0.5F, 9, -3, 2), rot(0.7F, 20, -2, 1), rot(0.85F, 28, -1, 0),
         rot(0.95F, 28, 0, 0), rot(1.1F, 22, 0, -1), rot(1.25F, 12, 0, -2), rot(1.4F, 2, 0, -3), rot(1.55F, -8, 0, -4), rot(1.7F, -20, 0, -4),
         rot(1.8F, -22, 0, -4), rot(2.0F, -22, 0, -4), rot(2.15F, 5, 0, -1), rot(2.3F, -1, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("head", rotation(rot(0.0F, 34, 6, 0), rot(0.15F, 35, 6, 0), rot(0.3F, 16, 5, 0), rot(0.5F, -8, 3, 0), rot(0.7F, -18, 2, 0),
         rot(0.85F, -24, 1, 0), rot(1.1F, -18, 0, 0), rot(1.4F, -8, 0, 0), rot(1.55F, -8, 0, 0), rot(1.7F, -16, 0, 0), rot(2.0F, -18, 0, 0),
         rot(2.15F, -2, 0, 0), rot(2.3F, 2, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("right_arm", rotation(rot(0.0F, -8, 0, 4), rot(0.5F, -9, 0, 4), rot(0.7F, -22, 0, 6), rot(0.85F, -30, 0, 6),
         rot(0.95F, -30, 0, 6), rot(1.1F, -24, 0, 6), rot(1.25F, -14, 0, 6), rot(1.4F, -40, 0, 4), rot(1.55F, -100, 0, -6),
         rot(1.7F, -150, 0, -16), rot(1.8F, -160, 0, -18), rot(2.0F, -162, 0, -18), rot(2.1F, -110, 0, -6), rot(2.2F, -24, 0, 4),
         rot(2.32F, 12, 0, 5), rot(2.5F, 0, 0, 0)))
      .addAnimation("left_arm", rotation(rot(0.0F, -28, 0, 8), rot(0.5F, -29, 0, 8), rot(0.7F, -34, 0, 5), rot(0.85F, -38, 0, 2),
         rot(0.95F, -38, 0, 2), rot(1.1F, -30, 0, -4), rot(1.25F, -18, 0, -8), rot(1.4F, -36, 0, -6), rot(1.57F, -92, 0, 10),
         rot(1.72F, -122, 0, 22), rot(1.82F, -128, 0, 26), rot(2.0F, -130, 0, 26), rot(2.12F, -96, 0, 8), rot(2.24F, -20, 0, -4),
         rot(2.36F, 10, 0, -4), rot(2.5F, 0, 0, 0)))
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
    * The slam (1.3 s, RuinGuardian.ATTACK_TICKS; the fists land at 0.6 s, RuinGuardian.ATTACK_HIT): a dip, the arms
    * swinging back to load; both rise together on one arc, out through the sides (never at whoever it faces), easing in,
    * the shoulders lifting, the fists meeting on the centre line high over its head, the back arched, risen onto its
    * toes; a hold; the whip down,
    * accelerating, torso driving forward, a stride into it; the contact held (0.6 to 0.72 s), a squash; the fists dragged
    * up out of the ground, slowly, and it eases back to rest.
    */
   public static final AnimationDefinition SLAM = AnimationDefinition.Builder.withLength(1.3F)
      .addAnimation("right_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, 12, 4, -2), rot(0.22F, -66, 50, 14), rot(0.32F, -138, 18, 24),
         rot(0.4F, -150, 4, 30), rot(0.48F, -153, 0, 30), rot(0.53F, -128, 0, 20), rot(0.57F, -80, 0, 6), rot(0.6F, -34, 0, -6),
         rot(0.72F, -36, 0, -6), rot(0.85F, -26, 0, -4), rot(1.0F, -13, 0, -2), rot(1.15F, -4, 0, 0), rot(1.3F, 0, 0, 0)))
      .addAnimation("left_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, 12, -4, 2), rot(0.22F, -66, -50, -14), rot(0.32F, -138, -18, -24),
         rot(0.4F, -150, -4, -30), rot(0.48F, -153, 0, -30), rot(0.53F, -128, 0, -20), rot(0.57F, -80, 0, -6), rot(0.6F, -34, 0, 6),
         rot(0.72F, -36, 0, 6), rot(0.85F, -26, 0, 4), rot(1.0F, -13, 0, 2), rot(1.15F, -4, 0, 0), rot(1.3F, 0, 0, 0)))
      // (the shoulders lift and draw in as the arms go up, so the fists meet a fist's height over the head)
      .addAnimation("right_arm", position(pos(0.0F, 0, 0, 0), pos(0.12F, 0, -0.5F, 0), pos(0.3F, 0.8F, 3, 0), pos(0.4F, 1.5F, 5, 0),
         pos(0.48F, 1.5F, 5, 0), pos(0.56F, 0.5F, 1.5F, 0), pos(0.6F, 0, 0, 0), pos(1.3F, 0, 0, 0)))
      .addAnimation("left_arm", position(pos(0.0F, 0, 0, 0), pos(0.12F, 0, -0.5F, 0), pos(0.3F, -0.8F, 3, 0), pos(0.4F, -1.5F, 5, 0),
         pos(0.48F, -1.5F, 5, 0), pos(0.56F, -0.5F, 1.5F, 0), pos(0.6F, 0, 0, 0), pos(1.3F, 0, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, 6, 0, 0), rot(0.24F, -4, 0, 0), rot(0.4F, -12, 0, 0), rot(0.48F, -13, 0, 0),
         rot(0.53F, -4, 0, 0), rot(0.57F, 12, 0, 0), rot(0.6F, 24, 0, 0), rot(0.72F, 24, 0, 0), rot(0.9F, 13, 0, 0), rot(1.1F, 3, 0, 0),
         rot(1.3F, 0, 0, 0)))
      .addAnimation("head", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, -4, 0, 0), rot(0.4F, -12, 0, 0), rot(0.48F, -12, 0, 0), rot(0.6F, -16, 0, 0),
         rot(0.72F, -16, 0, 0), rot(0.95F, -6, 0, 0), rot(1.3F, 0, 0, 0)))
      .addAnimation("root", position(pos(0.0F, 0, 0, 0), pos(0.12F, 0, -1.5F, 0), pos(0.3F, 0, 1.2F, 0), pos(0.4F, 0, 2, 0),
         pos(0.48F, 0, 2, 0), pos(0.6F, 0, -2.5F, 0), pos(0.64F, 0, -2.9F, 0), pos(0.72F, 0, -2.5F, 0), pos(0.9F, 0, -1.2F, 0),
         pos(1.1F, 0, -0.3F, 0), pos(1.3F, 0, 0, 0)))
      .addAnimation("right_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, 3, 0, 0), rot(0.48F, 3, 0, 0), rot(0.6F, -16, 0, 0), rot(0.72F, -16, 0, 0),
         rot(0.95F, -6, 0, 0), rot(1.3F, 0, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, -2, 0, 0), rot(0.48F, -2, 0, 0), rot(0.6F, 12, 0, 0), rot(0.72F, 12, 0, 0),
         rot(0.95F, 5, 0, 0), rot(1.3F, 0, 0, 0)))
      .build();

   /**
    * The fall (2.2 s, RuinGuardian.DEATH_TICKS): the death blow jolts it, head snapping up, arms flaring, the lights
    * flickering; it staggers a step back and catches itself (to 0.45 s); the knees give, faster and faster, and hit
    * (0.75 s), a squash; it holds there on its knees, swaying (to 1.2 s); it teeters back, then topples forward, faster
    * and faster, the arms trailing and flung out ahead as it hits face down (1.55 s); a rebound; then it crumbles, the head
    * first, then each arm, then the rest, sinking (1.7 to 2.1 s). What it guarded is left at the end, thrown up from the
    * rubble (RuinGuardian.tickDeath).
    */
   public static final AnimationDefinition FALL = AnimationDefinition.Builder.withLength(2.2F)
      .addAnimation("root", position(pos(0.0F, 0, 0, 0), pos(0.06F, 0, 0.5F, 0.5F), pos(0.15F, 0, 0, 1), pos(0.3F, 0, -0.3F, 2),
         pos(0.45F, 0, -0.6F, 2), pos(0.52F, 0, -1.5F, 2), pos(0.6F, 0, -3.8F, 1.8F), pos(0.68F, 0, -7.4F, 1.6F), pos(0.75F, 0, -10.8F, 1.5F),
         pos(0.79F, 0, -10, 1.5F), pos(0.83F, 0, -10.5F, 1.5F), pos(1.2F, 0, -10.5F, 1.5F), pos(1.27F, 0, -10.2F, 1.8F),
         pos(1.36F, 0, -10.6F, 1), pos(1.45F, 0, -11.4F, -0.5F), pos(1.55F, 0, -12.5F, -2.5F), pos(1.61F, 0, -12, -2.5F),
         pos(1.68F, 0, -12.6F, -2.5F), pos(1.8F, 0, -13, -2.5F), pos(2.1F, 0, -14.5F, -2.5F), pos(2.2F, 0, -14.5F, -2.5F)))
      .addAnimation("right_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.15F, 8, 0, 0), rot(0.3F, 20, 0, 0), rot(0.45F, 14, 0, 0), rot(0.52F, 22, 0, 0),
         rot(0.6F, 40, 0, 0), rot(0.68F, 60, 0, 0), rot(0.75F, 72, 0, 0), rot(1.2F, 72, 0, 0), rot(1.36F, 74, 0, 0), rot(1.45F, 80, 0, 0),
         rot(1.55F, 88, 0, 0), rot(2.2F, 88, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.15F, -4, 0, 0), rot(0.3F, -8, 0, 0), rot(0.45F, -4, 0, 0), rot(0.52F, 10, 0, 0),
         rot(0.6F, 34, 0, 0), rot(0.68F, 58, 0, 0), rot(0.75F, 72, 0, 0), rot(1.2F, 72, 0, 0), rot(1.38F, 75, 0, 0), rot(1.47F, 81, 0, 0),
         rot(1.57F, 88, 0, 0), rot(2.2F, 88, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -10, 0, 3), rot(0.15F, -6, 0, 1), rot(0.3F, -4, 0, -2), rot(0.45F, 10, 0, 0),
         rot(0.6F, 14, 0, -1), rot(0.75F, 20, 0, -2), rot(0.79F, 16, 0, -2), rot(0.83F, 19, 0, -2), rot(0.93F, 18, 0, -5), rot(1.03F, 20, 0, 3),
         rot(1.12F, 19, 0, -2), rot(1.2F, 20, 0, 1), rot(1.27F, 13, 0, 1), rot(1.36F, 24, 0, 0), rot(1.43F, 44, 0, -3), rot(1.49F, 66, 0, -6),
         rot(1.55F, 90, 0, -8), rot(1.61F, 81, 0, -8), rot(1.68F, 89, 0, -8), rot(1.75F, 88, 0, -8), rot(2.2F, 88, 0, -8)))
      .addAnimation("head", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -24, 0, 6), rot(0.2F, 10, 0, 0), rot(0.45F, 18, 4, 0), rot(0.75F, 14, 8, 0),
         rot(0.83F, 26, 10, 0), rot(1.0F, 30, 12, 0), rot(1.2F, 30, 14, 0), rot(1.27F, 22, 14, 0), rot(1.45F, 30, 18, 0), rot(1.55F, 6, 20, 0),
         rot(1.62F, 10, 20, 0), rot(1.75F, 8, 20, 0), rot(2.2F, 8, 20, 0)))
      .addAnimation("right_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -14, 0, 16), rot(0.2F, -6, 0, 10), rot(0.3F, 4, 0, 12),
         rot(0.45F, -4, 0, 10), rot(0.75F, -16, 0, 24), rot(0.83F, -10, 0, 20), rot(1.0F, -4, 0, 14), rot(1.2F, -4, 0, 12),
         rot(1.36F, -10, 0, 18), rot(1.45F, -60, 0, 22), rot(1.52F, -120, 0, 4), rot(1.57F, -165, 0, -18), rot(1.63F, -172, 0, -28),
         rot(2.2F, -172, 0, -28)))
      .addAnimation("left_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -12, 0, -14), rot(0.2F, -6, 0, -9), rot(0.3F, -10, 0, -10),
         rot(0.45F, -4, 0, -9), rot(0.77F, -14, 0, -24), rot(0.85F, -9, 0, -20), rot(1.0F, -4, 0, -14), rot(1.2F, -4, 0, -12),
         rot(1.38F, -12, 0, -18), rot(1.47F, -62, 0, -22), rot(1.54F, -124, 0, -4), rot(1.59F, -163, 0, 16), rot(1.65F, -168, 0, 26),
         rot(2.2F, -168, 0, 26)))
      // (it crumbles in turn: the head, each arm, the rest)
      .addAnimation("head", scale(size(0.0F, 1.0F), size(1.7F, 1.0F), size(1.85F, 0.62F), size(2.2F, 0.6F)))
      .addAnimation("right_arm", scale(size(0.0F, 1.0F), size(1.78F, 1.0F), size(1.95F, 0.72F), size(2.2F, 0.7F)))
      .addAnimation("left_arm", scale(size(0.0F, 1.0F), size(1.86F, 1.0F), size(2.02F, 0.72F), size(2.2F, 0.7F)))
      .addAnimation("body", scale(size(0.0F, 1.0F), size(1.9F, 1.0F), size(2.1F, 0.86F), size(2.2F, 0.85F)))
      .addAnimation("right_leg", scale(size(0.0F, 1.0F), size(1.95F, 1.0F), size(2.12F, 0.8F), size(2.2F, 0.8F)))
      .addAnimation("left_leg", scale(size(0.0F, 1.0F), size(1.95F, 1.0F), size(2.12F, 0.8F), size(2.2F, 0.8F)))
      .build();
}

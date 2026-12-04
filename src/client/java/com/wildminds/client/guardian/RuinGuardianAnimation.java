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

   // the kneeling statue, a vigil: the right knee down, the left raised with both fists stacked on it, the torso upright,
   // the head bowed under the lintel on its shoulder. Upright, it reads as a carved figure, not a crouching beast
   static final float ROOT_Y = -8.0F;

   public static final AnimationDefinition DORMANT = AnimationDefinition.Builder.withLength(1.0F).looping()
      .addAnimation("root", position(pos(0.0F, 0, ROOT_Y, 0), pos(1.0F, 0, ROOT_Y, 0)))
      .addAnimation("right_leg", rotation(rot(0.0F, 72, 0, 0), rot(1.0F, 72, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, -60, 0, 0), rot(1.0F, -60, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 4, -4, 0), rot(1.0F, 4, -4, 0)))
      .addAnimation("head", rotation(rot(0.0F, 40, 4, 0), rot(1.0F, 40, 4, 0)))
      .addAnimation("right_arm", rotation(rot(0.0F, -40, -30, -52), rot(1.0F, -40, -30, -52)))
      .addAnimation("left_arm", rotation(rot(0.0F, -44, 30, 12), rot(1.0F, -44, 30, 12)))
      .build();

   /**
    * Rising (2.5 s, RuinGuardian.WAKE_TICKS): stillness; the head lifts on its own, the eyes flickering on (0.15 to 0.5 s);
    * it loads: the torso leans forward onto its fists on the knee, the shoulders drop, and it holds (to 0.95 s); it pushes
    * up, the legs taking it, the fists coming off the knee (to 1.55 s); it rears: the back arched, the knees giving, the
    * arms rising forward and up over its head, the left a beat behind the right, and it holds there (to 2.05 s); then it
    * settles over half a second, easing past rest and back.
    */
   public static final AnimationDefinition WAKE = AnimationDefinition.Builder.withLength(2.5F)
      .addAnimation("root", position(pos(0.0F, 0, ROOT_Y, 0), pos(0.15F, 0, ROOT_Y, 0), pos(0.5F, 0, ROOT_Y, 0), pos(0.7F, 0, ROOT_Y - 0.6F, 0),
         pos(0.85F, 0, ROOT_Y - 1.3F, 0), pos(0.95F, 0, ROOT_Y - 1.3F, 0), pos(1.1F, 0, -7.0F, 0), pos(1.25F, 0, -4.4F, 0), pos(1.4F, 0, -2.0F, 0),
         pos(1.55F, 0, -0.3F, 0), pos(1.65F, 0, 0.4F, 0), pos(1.78F, 0, -0.8F, 0), pos(1.9F, 0, -1.3F, 0), pos(2.05F, 0, -1.2F, 0),
         pos(2.2F, 0, -1.8F, 0), pos(2.35F, 0, 0.3F, 0), pos(2.5F, 0, 0, 0)))
      .addAnimation("right_leg", rotation(rot(0.0F, 72, 0, 0), rot(0.5F, 72, 0, 0), rot(0.85F, 74, 0, 0), rot(0.95F, 74, 0, 0), rot(1.1F, 56, 0, 0),
         rot(1.25F, 34, 0, 0), rot(1.4F, 14, 0, 0), rot(1.55F, 3, 0, 0), rot(1.65F, -2, 0, 0), rot(1.85F, -9, 0, 0), rot(2.05F, -8, 0, 0),
         rot(2.2F, 3, 0, 0), rot(2.35F, -1, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, -60, 0, 0), rot(0.5F, -60, 0, 0), rot(0.85F, -56, 0, 0), rot(0.95F, -56, 0, 0),
         rot(1.1F, -44, 0, 0), rot(1.25F, -28, 0, 0), rot(1.4F, -13, 0, 0), rot(1.55F, -4, 0, 0), rot(1.65F, -2, 0, 0), rot(1.85F, -9, 0, 0),
         rot(2.05F, -8, 0, 0), rot(2.2F, 3, 0, 0), rot(2.35F, -1, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 4, -4, 0), rot(0.15F, 4, -4, 0), rot(0.5F, 6, -3, 0), rot(0.7F, 13, -2, 0), rot(0.85F, 18, -1, 0),
         rot(0.95F, 18, 0, 0), rot(1.1F, 15, 0, 0), rot(1.25F, 9, 0, 0), rot(1.4F, 2, 0, 0), rot(1.55F, -6, 0, 0), rot(1.7F, -20, 0, 0),
         rot(1.85F, -30, 0, 0), rot(2.05F, -30, 0, 0), rot(2.2F, -10, 0, 0), rot(2.32F, 5, 0, 0), rot(2.42F, -1, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("head", rotation(rot(0.0F, 40, 4, 0), rot(0.15F, 40, 4, 0), rot(0.3F, 22, 3, 0), rot(0.5F, -6, 2, 0), rot(0.7F, -10, 1, 0),
         rot(0.85F, -14, 0, 0), rot(1.1F, -10, 0, 0), rot(1.4F, -4, 0, 0), rot(1.7F, -16, 0, 0), rot(2.05F, -20, 0, 0), rot(2.2F, -4, 0, 0),
         rot(2.32F, 4, 0, 0), rot(2.42F, -1, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("right_arm", rotation(rot(0.0F, -40, -30, -52), rot(0.5F, -40, -30, -52), rot(0.7F, -42, -30, -50), rot(0.85F, -44, -30, -50),
         rot(0.95F, -44, -30, -50), rot(1.1F, -36, -24, -40), rot(1.25F, -24, -12, -22), rot(1.4F, -12, -4, -6), rot(1.55F, -8, 0, 2),
         rot(1.65F, -48, 0, 4), rot(1.75F, -104, 0, 0), rot(1.85F, -146, 0, -6), rot(2.05F, -158, 0, -8), rot(2.18F, -96, 0, -2),
         rot(2.3F, 10, 0, 4), rot(2.42F, -4, 0, 0), rot(2.5F, 0, 0, 0)))
      .addAnimation("left_arm", rotation(rot(0.0F, -44, 30, 12), rot(0.5F, -44, 30, 12), rot(0.7F, -46, 30, 12), rot(0.85F, -48, 30, 12),
         rot(0.95F, -48, 30, 12), rot(1.1F, -40, 24, 8), rot(1.25F, -26, 12, 2), rot(1.4F, -12, 4, -2), rot(1.55F, -8, 0, -2),
         rot(1.67F, -10, 0, -2), rot(1.77F, -52, 0, -4), rot(1.87F, -108, 0, 0), rot(1.97F, -148, 0, 6), rot(2.08F, -156, 0, 8),
         rot(2.21F, -92, 0, 2), rot(2.33F, 10, 0, -4), rot(2.44F, -3, 0, 0), rot(2.5F, 0, 0, 0)))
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
    * swinging back to load; the fists come together in front of its chest and rise together, in front of it, up over its
    * head, the back arching, onto its toes; a hold; the whip down, the fists together on its centre line, accelerating,
    * the torso folding deep, a stride into it, so they land close in front of its own feet; the contact held (0.6 to
    * 0.72 s), a squash; then it hauls itself back up, slowly, to rest.
    */
   public static final AnimationDefinition SLAM = AnimationDefinition.Builder.withLength(1.3F)
      .addAnimation("right_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, 14, 0, 2), rot(0.22F, -76, -28, 0), rot(0.32F, -108, -29, 7),
         rot(0.42F, -159, -3, 26), rot(0.48F, -164, 0, 25), rot(0.53F, -140, 0, 36), rot(0.57F, -92, -30, 5), rot(0.6F, -48, -20, -16),
         rot(0.72F, -50, -20, -16), rot(0.85F, -36, -12, -10), rot(1.0F, -20, -6, -5), rot(1.15F, -6, -2, -1), rot(1.3F, 0, 0, 0)))
      .addAnimation("left_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, 14, 0, -2), rot(0.22F, -76, 28, 0), rot(0.32F, -108, 29, -7),
         rot(0.42F, -159, 3, -26), rot(0.48F, -164, 0, -25), rot(0.53F, -140, 0, -36), rot(0.57F, -92, 30, -5), rot(0.6F, -48, 20, 16),
         rot(0.72F, -50, 20, 16), rot(0.85F, -36, 12, 10), rot(1.0F, -20, 6, 5), rot(1.15F, -6, 2, 1), rot(1.3F, 0, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, 6, 0, 0), rot(0.22F, 2, 0, 0), rot(0.32F, -6, 0, 0), rot(0.42F, -12, 0, 0),
         rot(0.48F, -14, 0, 0), rot(0.53F, -2, 0, 0), rot(0.57F, 18, 0, 0), rot(0.6F, 50, 0, 0), rot(0.72F, 48, 0, 0), rot(0.9F, 24, 0, 0),
         rot(1.1F, 6, 0, 0), rot(1.3F, 0, 0, 0)))
      .addAnimation("head", rotation(rot(0.0F, 0, 0, 0), rot(0.12F, -4, 0, 0), rot(0.42F, -12, 0, 0), rot(0.48F, -12, 0, 0), rot(0.6F, -36, 0, 0),
         rot(0.72F, -36, 0, 0), rot(0.95F, -12, 0, 0), rot(1.3F, 0, 0, 0)))
      .addAnimation("root", position(pos(0.0F, 0, 0, 0), pos(0.12F, 0, -1.5F, 0), pos(0.22F, 0, -0.5F, 0), pos(0.32F, 0, 1, 0), pos(0.42F, 0, 2, 0),
         pos(0.48F, 0, 2, 0), pos(0.53F, 0, 0.5F, 0), pos(0.57F, 0, -1.5F, 0), pos(0.6F, 0, -5, 0), pos(0.64F, 0, -5.4F, 0), pos(0.72F, 0, -5, 0),
         pos(0.9F, 0, -2.4F, 0), pos(1.1F, 0, -0.6F, 0), pos(1.3F, 0, 0, 0)))
      .addAnimation("right_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.42F, 3, 0, 0), rot(0.48F, 3, 0, 0), rot(0.57F, -8, 0, 0), rot(0.6F, -22, 0, 0),
         rot(0.72F, -22, 0, 0), rot(0.95F, -8, 0, 0), rot(1.3F, 0, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.42F, -2, 0, 0), rot(0.48F, -2, 0, 0), rot(0.57F, 6, 0, 0), rot(0.6F, 18, 0, 0),
         rot(0.72F, 18, 0, 0), rot(0.95F, 6, 0, 0), rot(1.3F, 0, 0, 0)))
      .build();

   /**
    * The fall (2.2 s, RuinGuardian.DEATH_TICKS): the death blow jolts it back and twists it, head snapping up, the lights
    * flickering; it steps back and lurches sideways onto its left foot (to 0.45 s); the knees give, sagging faster and
    * faster, and hit (0.75 s); it sways there on its knees, teeters back, then topples forward, faster and faster (1.08
    * to 1.55 s), the arms trailing and flung out ahead as it hits face down; a rebound, and it settles. Then it comes
    * apart: the head rolls off, each arm breaks away, the lintel slides off its back to the ground (1.7 to 2.1 s). What
    * it guarded is left at 1.8 s, thrown out from the rubble (RuinGuardian.LOOT_TICK).
    */
   public static final AnimationDefinition FALL = AnimationDefinition.Builder.withLength(2.2F)
      .addAnimation("root", position(pos(0.0F, 0, 0, 0), pos(0.06F, 0, 0.5F, 0.8F), pos(0.15F, 0, 0, 1.6F), pos(0.25F, 0, -0.4F, 2.6F),
         pos(0.35F, 1.6F, -0.6F, 2.8F), pos(0.45F, 2.4F, -1.0F, 2.6F), pos(0.55F, 2.2F, -3.4F, 2.4F), pos(0.65F, 2.0F, -7.2F, 2.0F),
         pos(0.75F, 1.8F, -10.8F, 1.8F), pos(0.79F, 1.8F, -10.2F, 1.8F), pos(0.84F, 1.8F, -10.6F, 1.8F), pos(1.0F, 1.8F, -10.6F, 1.8F),
         pos(1.08F, 1.8F, -10.4F, 2.0F), pos(1.25F, 1.8F, -10.8F, 0.6F), pos(1.38F, 1.8F, -11.2F, -0.8F), pos(1.48F, 1.8F, -11.8F, -2.2F),
         pos(1.55F, 1.8F, -12.4F, -2.8F), pos(1.61F, 1.8F, -11.4F, -2.8F), pos(1.68F, 1.8F, -11.9F, -2.8F), pos(1.9F, 1.8F, -11.8F, -2.8F),
         pos(2.1F, 1.8F, -12.6F, -2.8F), pos(2.2F, 1.8F, -12.6F, -2.8F)))
      .addAnimation("right_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -6, 0, 0), rot(0.15F, -4, 0, 0), rot(0.25F, 22, 0, 0), rot(0.35F, 14, 0, 0),
         rot(0.45F, 10, 0, 0), rot(0.55F, 34, 0, 0), rot(0.65F, 58, 0, 0), rot(0.75F, 72, 0, 0), rot(1.08F, 72, 0, 0), rot(1.25F, 74, 0, 0),
         rot(1.4F, 80, 0, 0), rot(1.55F, 88, 0, 0), rot(2.2F, 88, 0, 0)))
      .addAnimation("left_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, 4, 0, 0), rot(0.15F, 2, 0, 0), rot(0.25F, -6, 0, -2), rot(0.35F, -8, 0, -9),
         rot(0.45F, -4, 0, -7), rot(0.55F, 24, 0, -3), rot(0.65F, 52, 0, 0), rot(0.75F, 72, 0, 0), rot(1.08F, 72, 0, 0), rot(1.27F, 75, 0, 0),
         rot(1.42F, 81, 0, 0), rot(1.57F, 88, 0, 0), rot(2.2F, 88, 0, 0)))
      .addAnimation("body", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -12, 14, 4), rot(0.15F, -8, 10, 2), rot(0.25F, -4, 4, -2), rot(0.35F, 2, 0, 10),
         rot(0.45F, 8, 0, 6), rot(0.55F, 12, 0, 2), rot(0.65F, 16, 0, 0), rot(0.75F, 22, 0, -2), rot(0.79F, 17, 0, -2), rot(0.84F, 20, 0, -2),
         rot(0.92F, 19, 0, -5), rot(1.0F, 20, 0, 2), rot(1.08F, 16, 0, 1), rot(1.18F, 24, 0, 0), rot(1.28F, 38, 0, -2), rot(1.38F, 56, 0, -4),
         rot(1.47F, 76, 0, -7), rot(1.55F, 92, 0, -8), rot(1.61F, 82, 0, -8), rot(1.68F, 89, 0, -8), rot(1.75F, 87, 0, -8), rot(2.2F, 88, 0, -8)))
      .addAnimation("head", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -24, -10, 6), rot(0.2F, 8, -4, 0), rot(0.45F, 16, 4, 0), rot(0.75F, 14, 8, 0),
         rot(0.84F, 26, 10, 0), rot(1.0F, 30, 12, 0), rot(1.08F, 22, 12, 0), rot(1.3F, 30, 16, 0), rot(1.47F, 14, 20, 0), rot(1.55F, 6, 20, 0),
         rot(1.62F, 12, 20, 0), rot(1.7F, 8, 20, 0), rot(1.82F, 24, 34, 14), rot(1.95F, 64, 48, 30), rot(2.2F, 70, 50, 32)))
      .addAnimation("head", position(pos(0.0F, 0, 0, 0), pos(1.7F, 0, 0, 0), pos(1.8F, 1, 2, 0), pos(1.92F, 2, 5, -1), pos(2.0F, 2.5F, 6, -1),
         pos(2.2F, 2.5F, 6, -1)))
      .addAnimation("right_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -14, 0, 16), rot(0.2F, -6, 0, 10), rot(0.3F, 4, 0, 12),
         rot(0.45F, -4, 0, 18), rot(0.75F, -16, 0, 24), rot(0.84F, -10, 0, 20), rot(1.0F, -4, 0, 14), rot(1.12F, -2, 0, 12),
         rot(1.3F, -8, 0, 16), rot(1.45F, -40, 0, 22), rot(1.55F, -110, 0, 8), rot(1.62F, -165, 0, -18), rot(1.68F, -172, 0, -28),
         rot(1.78F, -172, 0, -28), rot(1.9F, -170, 18, -40), rot(2.2F, -170, 20, -42)))
      .addAnimation("left_arm", rotation(rot(0.0F, 0, 0, 0), rot(0.06F, -12, 0, -14), rot(0.2F, -6, 0, -9), rot(0.3F, -10, 0, -12),
         rot(0.45F, -4, 0, -6), rot(0.77F, -14, 0, -24), rot(0.86F, -9, 0, -20), rot(1.0F, -4, 0, -14), rot(1.14F, -2, 0, -12),
         rot(1.33F, -10, 0, -16), rot(1.48F, -44, 0, -22), rot(1.58F, -114, 0, -8), rot(1.65F, -163, 0, 16), rot(1.71F, -168, 0, 26),
         rot(1.86F, -168, 0, 26), rot(1.98F, -166, -16, 38), rot(2.2F, -166, -18, 40)))
      // (it comes apart: each arm breaks off at the shoulder and slides out, the lintel slides off its back to the ground)
      .addAnimation("right_arm", position(pos(0.0F, 0, 0, 0), pos(1.78F, 0, 0, 0), pos(1.9F, -2.5F, 1.5F, -0.5F), pos(2.0F, -3.5F, 2, -1),
         pos(2.2F, -3.5F, 2, -1)))
      .addAnimation("left_arm", position(pos(0.0F, 0, 0, 0), pos(1.86F, 0, 0, 0), pos(1.98F, 2.5F, 1.5F, -0.5F), pos(2.08F, 3.5F, 2, -1),
         pos(2.2F, 3.5F, 2, -1)))
      .addAnimation("relic", position(pos(0.0F, 0, 0, 0), pos(1.9F, 0, 0, 0), pos(1.98F, -3, 0, 1), pos(2.08F, -9, 0, -6), pos(2.16F, -11, 0, -10),
         pos(2.2F, -11, 0, -10)))
      .addAnimation("relic", rotation(rot(0.0F, 0, 0, 0), rot(1.9F, 0, 0, 0), rot(2.04F, 0, 0, -26), rot(2.16F, 0, 6, -70), rot(2.2F, 0, 6, -74)))
      .build();
}

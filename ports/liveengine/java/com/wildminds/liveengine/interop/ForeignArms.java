package com.wildminds.liveengine.interop;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;

public final class ForeignArms {
   private static final String PUNCHY = "punchy.client.";
   private static boolean looked;
   private static MethodHandle punchyHidden;
   private static boolean wanted;
   private static boolean aside;
   private static Object handler;
   private static MethodHandle resolve;
   private static MethodHandle sourceHand;
   private static MethodHandle clearSource;
   private static MethodHandle useArm;
   private static MethodHandle speed;
   private static MethodHandle activeArm;
   private static MethodHandle playBlended;
   private static MethodHandle stopBlended;
   private static MethodHandle current;
   private static MethodHandle holds;
   @Nullable
   private static Object playing;
   @Nullable
   private static String playingName;

   private ForeignArms() {
   }

   public static boolean present() {
      if (!looked) {
         look();
      }

      return punchyHidden != null;
   }

   public static boolean animates() {
      if (!looked) {
         look();
      }

      return handler != null;
   }

   public static boolean knows(String name) {
      if (!animates()) {
         return false;
      } else {
         try {
            return (Object)resolve.invoke((String)name, (Minecraft)Minecraft.getInstance(), (InteractionHand)InteractionHand.MAIN_HAND) != null;
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   public static void want() {
      wanted = true;
   }

   public static void frame(boolean expected) {
      if (present()) {
         boolean hide = wanted || expected;
         wanted = false;
         if (hide || aside) {
            try {
               punchyHidden.invoke((boolean)hide);
               aside = hide;
            } catch (Throwable var3) {
               punchyHidden = null;
            }
         }
      }
   }

   public static void clip(@Nullable String name, InteractionHand hand) {
      if (animates() && !Objects.equals(name, playingName)) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (playing != null && (Object)current.invoke((Object)handler) == playing) {
               stopBlended.invoke((Object)handler);
               clearSource.invoke();
            }

            playing = null;
            playingName = name;
            if (name == null) {
               return;
            }

            Object clip = (Object)resolve.invoke((String)name, (Minecraft)mc, (InteractionHand)hand);
            if (clip == null) {
               return;
            }

            sourceHand.invoke((Minecraft)mc, (InteractionHand)hand);
            activeArm.invoke((Object)handler, (HumanoidArm)(HumanoidArm)useArm.invoke((Minecraft)mc, (InteractionHand)hand));
            playBlended.invoke((Object)handler, (Object)clip, (float)(float)speed.invoke((Object)clip), (boolean)(boolean)holds.invoke((Object)clip));
            playing = clip;
         } catch (Throwable var4) {
            handler = null;
            playing = null;
            playingName = null;
         }
      }
   }

   private static synchronized void look() {
      if (!looked) {
         Lookup lookup = MethodHandles.publicLookup();
         ClassLoader loader = ForeignArms.class.getClassLoader();

         try {
            Class<?> renderer = Class.forName("punchy.client.render.PunchyArmRenderer", false, loader);
            punchyHidden = lookup.findStatic(renderer, "setFirstPersonHidden", MethodType.methodType(void.class, boolean.class));
         } catch (LinkageError | ReflectiveOperationException var6) {
            punchyHidden = null;
         }

         try {
            Class<?> manager = Class.forName("punchy.client.animation.PunchyAnimationManager", false, loader);
            Class<?> poses = Class.forName("punchy.client.animation.PoseHandler", false, loader);
            Class<?> clip = Class.forName("punchy.client.animation.data.AnimationClip", false, loader);
            resolve = lookup.findStatic(manager, "resolveNamedClip", MethodType.methodType(clip, String.class, Minecraft.class, InteractionHand.class));
            sourceHand = lookup.findStatic(manager, "setSourceHand", MethodType.methodType(void.class, Minecraft.class, InteractionHand.class));
            clearSource = lookup.findStatic(manager, "clearSourceHand", MethodType.methodType(void.class));
            useArm = lookup.findStatic(manager, "getUseArm", MethodType.methodType(HumanoidArm.class, Minecraft.class, InteractionHand.class));
            speed = lookup.findStatic(manager, "clipSpeedMultiplier", MethodType.methodType(float.class, clip));
            activeArm = lookup.findVirtual(poses, "setActiveArm", MethodType.methodType(void.class, HumanoidArm.class));
            playBlended = lookup.findVirtual(poses, "playWithBlendFromCurrent", MethodType.methodType(void.class, clip, float.class, boolean.class));
            stopBlended = lookup.findVirtual(poses, "stopImmediateWithBlendOut", MethodType.methodType(void.class));
            current = lookup.findVirtual(poses, "getCurrentClip", MethodType.methodType(clip));
            holds = lookup.findVirtual(clip, "isHoldOnLastFrame", MethodType.methodType(boolean.class));
            handler = (Object)lookup.findStaticGetter(manager, "POSE_HANDLER", poses).invoke();
         } catch (Throwable var5) {
            handler = null;
         }

         looked = true;
      }
   }
}

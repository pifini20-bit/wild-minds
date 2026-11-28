package com.wildminds.liveengine.anim.core.limb;

import java.util.Locale;
import java.util.function.Consumer;

public final class LimbDebug {
   public static volatile Consumer<String> info = line -> {};
   public static volatile Consumer<String> warning = line -> {};
   public static volatile boolean log = false;
   public static volatile float forceDelta = 0.0F;
   public static volatile boolean noWrite = false;
   public static volatile float poseShare = Float.NaN;
   public static volatile boolean shift = true;
   public static volatile LimbDebug.Plant plant = LimbDebug.Plant.TERRAIN;

   private LimbDebug() {
   }

   public static void reset() {
      log = false;
      forceDelta = 0.0F;
      noWrite = false;
      poseShare = Float.NaN;
      shift = true;
      plant = LimbDebug.Plant.TERRAIN;
      Smoothing.on = true;
   }

   static void say(String format, Object... args) {
      info.accept(String.format(Locale.ROOT, format.replace("%n", ""), args));
   }

   public static enum Plant {
      OFF,
      TERRAIN,
      ALWAYS;
   }
}

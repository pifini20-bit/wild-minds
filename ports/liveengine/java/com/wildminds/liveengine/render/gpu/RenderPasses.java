package com.wildminds.liveengine.render.gpu;

public final class RenderPasses {
   private static int cameraStages;
   private static int shadowStages;
   private static int cameraDraws;
   private static int shadowDraws;
   private static int lastCameraStages;
   private static int lastShadowStages;
   private static int lastCameraDraws;
   private static int lastShadowDraws;

   private RenderPasses() {
   }

   static void stage(boolean shadow) {
      if (shadow) {
         shadowStages++;
      } else {
         cameraStages++;
      }
   }

   static void drew(boolean shadow) {
      if (shadow) {
         shadowDraws++;
      } else {
         cameraDraws++;
      }
   }

   static void frameEnd() {
      lastCameraStages = cameraStages;
      lastShadowStages = shadowStages;
      lastCameraDraws = cameraDraws;
      lastShadowDraws = shadowDraws;
      cameraStages = 0;
      shadowStages = 0;
      cameraDraws = 0;
      shadowDraws = 0;
   }

   public static int cameraDrawsLastFrame() {
      return lastCameraDraws;
   }

   public static String report() {
      return lastCameraStages
         + " camera / "
         + lastShadowStages
         + " shadow entity-pass ends, "
         + lastCameraDraws
         + " camera / "
         + lastShadowDraws
         + " shadow body draws";
   }
}

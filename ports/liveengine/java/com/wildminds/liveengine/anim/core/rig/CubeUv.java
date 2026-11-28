package com.wildminds.liveengine.anim.core.rig;

public record CubeUv(boolean box, double u, double v, CubeUv.Face[] faces) {
   public static CubeUv box(double u, double v) {
      return new CubeUv(true, u, v, null);
   }

   public static CubeUv perFace(CubeUv.Face[] faces) {
      return new CubeUv(false, 0.0, 0.0, faces);
   }

   public record Face(boolean drawn, double u, double v, double width, double height, int rotation) {
   }
}

package com.wildminds.liveengine.anim.core.model.source;

import java.util.List;
import com.wildminds.liveengine.anim.core.rig.CubeUv;

public record ModelSource(
   String id,
   String rig,
   int textureWidth,
   int textureHeight,
   List<ModelSource.CubeSource> cubes,
   List<ModelSource.MembraneSource> membranes,
   List<ModelSource.MaterialSource> materials
) {
   public record CornerSource(double[] offset, ModelSource.Follow follow) {
   }

   public record CubeSource(
      String bone,
      double[] origin,
      double[] size,
      double[] pivot,
      double[] rotation,
      double inflate,
      boolean mirror,
      CubeUv uv,
      int material,
      ModelSource.CornerSource[] corners,
      int subdivision
   ) {
   }

   public record Follow(String bone, int helper) {
      public static final int BONE = -1;

      public static ModelSource.Follow bone(String bone) {
         return new ModelSource.Follow(bone, -1);
      }
   }

   public record MaterialSource(int kind, int textureSlot, int tintSlot) {
   }

   public record MembraneSource(
      String[] corners,
      double[][] offsets,
      float[][] uvTop,
      float[][] uvBottom,
      float[] dorsal,
      String dorsalAnchor,
      float restRatio,
      String[] foldRef,
      int creasePeak,
      float uStart,
      float uEnd,
      boolean edgeExtension,
      int material
   ) {
   }
}

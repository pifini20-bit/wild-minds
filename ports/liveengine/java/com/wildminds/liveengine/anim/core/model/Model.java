package com.wildminds.liveengine.anim.core.model;

import java.util.Arrays;
import com.wildminds.liveengine.anim.core.rig.RigReader;

public final class Model {
   public static final int RIGID = 0;
   public static final int STRETCHED = 1;
   public static final int SUBDIVIDED = 2;
   public static final int MEMBRANE = 3;
   public static final int RANGES = 4;
   public static final int SOLID = 0;
   public static final int CUTOUT = 1;
   public static final int TRANSLUCENT = 2;
   public static final int EMISSIVE = 3;
   public static final int MEMBRANE_KIND = 4;
   public static final int MIRROR = 1;
   public static final int BOX_UV = 2;
   public static final int ZERO_X = 4;
   public static final int ZERO_Y = 8;
   public static final int ZERO_Z = 16;
   public static final int EXTENT_FLOATS = 9;
   final String id;
   final long rigHash;
   final int mark;
   final long seed;
   final int bones;
   final int textureWidth;
   final int textureHeight;
   final float[] bounds;
   final float[] extents;
   final int[] cornerFollow;
   final float[] cornerPoint;
   final int[] cubeCorner;
   final byte[] cubeFlags;
   final byte[] faceMask;
   final float[] faceUv;
   final float[] faceNormal;
   final byte[] material;
   final byte[] range;
   final byte[] subdivision;
   final int[] rangeStart;
   final Model.Profile[] profiles;
   final int[] profileOf;
   final Model.Material[] materials;

   public Model(
      String id,
      long rigHash,
      int mark,
      long seed,
      int bones,
      int textureWidth,
      int textureHeight,
      float[] bounds,
      float[] extents,
      int[] cornerFollow,
      float[] cornerPoint,
      int[] cubeCorner,
      byte[] cubeFlags,
      byte[] faceMask,
      float[] faceUv,
      float[] faceNormal,
      byte[] material,
      byte[] range,
      byte[] subdivision,
      Model.Profile[] profiles,
      Model.Material[] materials
   ) {
      this.id = id;
      this.rigHash = rigHash;
      this.mark = mark;
      this.seed = seed;
      this.bones = bones;
      this.textureWidth = textureWidth;
      this.textureHeight = textureHeight;
      this.bounds = bounds;
      this.extents = extents;
      this.cornerFollow = cornerFollow;
      this.cornerPoint = cornerPoint;
      this.cubeCorner = cubeCorner;
      this.cubeFlags = cubeFlags;
      this.faceMask = faceMask;
      this.faceUv = faceUv;
      this.faceNormal = faceNormal;
      this.material = material;
      this.range = range;
      this.subdivision = subdivision;
      this.profiles = profiles;
      this.materials = materials;
      int cubes = range.length;
      this.rangeStart = new int[5];
      int r = 0;

      for (int c = 0; r <= 4; r++) {
         while (c < cubes && range[c] < r) {
            c++;
         }

         this.rangeStart[r] = c;
      }

      for (int c = 1; c < cubes; c++) {
         if (range[c] < range[c - 1]) {
            throw new IllegalArgumentException("cubes out of range order");
         }
      }

      this.profileOf = new int[cubes];
      Arrays.fill(this.profileOf, -1);
      r = 0;

      while (r < profiles.length) {
         this.profileOf[profiles[r].cube()] = r++;
      }
   }

   public String id() {
      return this.id;
   }

   public long rigHash() {
      return this.rigHash;
   }

   public int mark() {
      return this.mark;
   }

   public long seed() {
      return this.seed;
   }

   public int bones() {
      return this.bones;
   }

   public int textureWidth() {
      return this.textureWidth;
   }

   public int textureHeight() {
      return this.textureHeight;
   }

   public float[] bounds() {
      return this.bounds;
   }

   public int corners() {
      return this.cornerFollow.length;
   }

   public int follow(int corner) {
      return this.cornerFollow[corner];
   }

   public float pointX(int corner) {
      return this.cornerPoint[corner * 3];
   }

   public float pointY(int corner) {
      return this.cornerPoint[corner * 3 + 1];
   }

   public float pointZ(int corner) {
      return this.cornerPoint[corner * 3 + 2];
   }

   public int cubes() {
      return this.range.length;
   }

   public int cubeCorner(int cube, int slot) {
      return this.cubeCorner[cube * 8 + slot];
   }

   public int flags(int cube) {
      return this.cubeFlags[cube] & 0xFF;
   }

   public int faceMask(int cube) {
      return this.faceMask[cube] & 0xFF;
   }

   public int faceCorner(int cube, int face, int k) {
      if (this.range(cube) == 3) {
         return this.cubeCorner[cube * 8 + k];
      } else {
         int flags = this.flags(cube);
         int[] slots = RigReader.faceCorners(face, (flags & 1) != 0, (flags & 2) != 0);
         return this.cubeCorner[cube * 8 + slots[k]];
      }
   }

   public float u(int cube, int face, int k) {
      return this.faceUv[(cube * 6 + face) * 8 + k * 2];
   }

   public float v(int cube, int face, int k) {
      return this.faceUv[(cube * 6 + face) * 8 + k * 2 + 1];
   }

   public float normal(int cube, int face, int axis) {
      return this.faceNormal[(cube * 6 + face) * 3 + axis];
   }

   public int flips(int cube) {
      int f = this.flags(cube);
      boolean zx = (f & 4) != 0;
      boolean zy = (f & 8) != 0;
      boolean zz = (f & 16) != 0;
      return (!zy && !zz ? 0 : 1) | (!zx && !zz ? 0 : 2) | (!zx && !zy ? 0 : 4);
   }

   public int material(int cube) {
      return this.material[cube];
   }

   public int range(int cube) {
      return this.range[cube];
   }

   public int subdivision(int cube) {
      return this.subdivision[cube];
   }

   public int rangeStart(int range) {
      return this.rangeStart[range];
   }

   public int rangeCount(int range) {
      return this.rangeStart[range + 1] - this.rangeStart[range];
   }

   public Model.Profile[] profiles() {
      return this.profiles;
   }

   public int profileOf(int cube) {
      return this.profileOf[cube];
   }

   public Model.Material[] materials() {
      return this.materials;
   }

   public boolean hasCubes(int bone) {
      return !Float.isNaN(this.extents[bone * 9]);
   }

   public float extent(int bone, int at) {
      return this.extents[bone * 9 + at];
   }

   public int boneOf(int cube) {
      return this.cornerFollow[this.cubeCorner[cube * 8]];
   }

   public record Material(int kind, int textureSlot, int tintSlot) {
   }

   public record Profile(
      int cube,
      int anchor,
      float dorsalX,
      float dorsalY,
      float dorsalZ,
      int creasePeak,
      float uStart,
      float uEnd,
      boolean pinU0,
      boolean pinU1,
      float peakScale,
      int[] foldRef,
      float restRatio,
      boolean edgeExtension,
      int phase
   ) {
   }
}

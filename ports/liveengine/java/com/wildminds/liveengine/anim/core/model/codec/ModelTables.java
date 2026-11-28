package com.wildminds.liveengine.anim.core.model.codec;

import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;

public record ModelTables(
   String id,
   long rigHash,
   int mark,
   int bones,
   int textureWidth,
   int textureHeight,
   float[] bounds,
   float[] extents,
   int[] cornerFollow,
   int[] cornerOffset,
   int[] cubeCorner,
   byte[] cubeFlags,
   byte[] faceMask,
   int[] cubeUv,
   short[] cubeNormal,
   byte[] material,
   byte[] range,
   byte[] subdivision,
   Model.Profile[] profiles,
   Model.Material[] materials
) {
   public static final float CORNER_STEP = 1024.0F;
   public static final float UV_STEP = 65536.0F;
   public static final float NORMAL_STEP = 32767.0F;

   public static int corner(float offset) {
      return Math.round(offset * 1024.0F);
   }

   public static float corner(float pivot, int offset) {
      return pivot + offset / 1024.0F;
   }

   public static int uv(float value) {
      return Math.round(value * 65536.0F);
   }

   public static short normal(float value) {
      return (short)Math.round(Math.max(-1.0F, Math.min(1.0F, value)) * 32767.0F);
   }

   public static float[] followPivots(Rig rig) {
      float[] out = new float[(rig.size() + rig.helpers().size()) * 3];

      for (RigBone bone : rig.bones()) {
         out[bone.index() * 3] = bone.pivotX() / 16.0F;
         out[bone.index() * 3 + 1] = bone.pivotY() / 16.0F;
         out[bone.index() * 3 + 2] = bone.pivotZ() / 16.0F;
      }

      for (int h = 0; h < rig.helpers().size(); h++) {
         RigBone bone = rig.bone(rig.helpers().get(h).bone());
         int at = (rig.size() + h) * 3;
         out[at] = bone.pivotX() / 16.0F;
         out[at + 1] = bone.pivotY() / 16.0F;
         out[at + 2] = bone.pivotZ() / 16.0F;
      }

      return out;
   }
}

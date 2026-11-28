package com.wildminds.liveengine.anim.core.rig;

import java.util.List;
import java.util.Map;

public final class RootScale {
   private RootScale() {
   }

   public static void apply(RigWrite write, Skeleton skeleton, String root, float scale, Map<String, float[]> written) {
      write.set(root, BoneAxis.SCALE_X, scale);
      write.set(root, BoneAxis.SCALE_Y, scale);
      write.set(root, BoneAxis.SCALE_Z, scale);
      Bone bone = skeleton.getBoneOrNull(root);
      if (bone != null) {
         List<Bone> chain = BoneFk.ancestorsTopDown(bone, skeleton);

         for (int i = 0; i < chain.size() - 1; i++) {
            String name = chain.get(i).getName();
            if (write.has(name)) {
               float[] last = written.computeIfAbsent(name, n -> new float[]{Float.NaN, Float.NaN, Float.NaN});

               for (int a = 0; a < 3; a++) {
                  BoneAxis axis = BoneAxis.values()[BoneAxis.POS_X.ordinal() + a];
                  float now = write.read(name, axis);
                  if (now != 0.0F && now != last[a]) {
                     last[a] = now * scale;
                     write.set(name, axis, last[a]);
                  }
               }
            }
         }
      }
   }
}

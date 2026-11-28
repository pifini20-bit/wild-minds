package com.wildminds.liveengine.anim.rig;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.RigWrite;

final class BlendMemory {
   static final BoneAxis[] CHANNELS = new BoneAxis[]{BoneAxis.ROT_X, BoneAxis.ROT_Y, BoneAxis.ROT_Z, BoneAxis.POS_X, BoneAxis.POS_Y, BoneAxis.POS_Z};
   private final Map<String, float[]> channels = new HashMap<>();

   void blend(RigWrite write, String bone, int c, double target, double weight) {
      BoneAxis axis = CHANNELS[c];
      float[] mem = this.channels.computeIfAbsent(bone, b -> unset());
      float cur = write.read(bone, axis);
      float base = !Float.isNaN(mem[c]) && cur == mem[c] ? cur - mem[6 + c] : cur;
      float value = (float)(base + (target - base) * weight);
      write.add(bone, axis, value - cur);
      mem[c] = write.read(bone, axis);
      mem[6 + c] = mem[c] - base;
   }

   void giveBack(RigWrite write) {
      if (!this.channels.isEmpty()) {
         for (Entry<String, float[]> e : this.channels.entrySet()) {
            float[] mem = e.getValue();

            for (int c = 0; c < 6; c++) {
               if (!Float.isNaN(mem[c]) && mem[6 + c] != 0.0F && write.read(e.getKey(), CHANNELS[c]) == mem[c]) {
                  write.add(e.getKey(), CHANNELS[c], -mem[6 + c]);
               }
            }
         }

         this.channels.clear();
      }
   }

   private static float[] unset() {
      float[] mem = new float[12];
      Arrays.fill(mem, 0, 6, Float.NaN);
      return mem;
   }
}

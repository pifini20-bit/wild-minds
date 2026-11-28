package com.wildminds.liveengine.render;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import com.wildminds.liveengine.anim.core.rig.RootScale;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.chassis.FaunaBase;

final class SizePass implements RigPass {
   private static final Map<FaunaBase, Map<String, float[]>> WRITTEN = Collections.synchronizedMap(new WeakHashMap<>());

   @Override
   public String name() {
      return "size";
   }

   @Override
   public void solve(RigFrame frame) {
      applySizeScaling(frame);
   }

   private static void applySizeScaling(RigFrame frame) {
      FaunaBase body = (FaunaBase)frame.body;
      float scale = frame.spec.size().multiplier();
      String root = FaunaProceduralAnimator.first(frame, "root");
      if (root != null) {
         RootScale.apply(frame.write, frame.skeleton, root, scale, WRITTEN.computeIfAbsent(body, b -> new HashMap<>()));
      }
   }
}

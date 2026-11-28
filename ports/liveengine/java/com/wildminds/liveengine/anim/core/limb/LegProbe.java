package com.wildminds.liveengine.anim.core.limb;

import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;

public interface LegProbe {
   boolean drawing();

   boolean watching();

   void sample(LimbRig var1);

   String snapshot(LimbRig var1);

   Vec3 drawnFoot(String var1, Vec3 var2);

   void drawFoot(Vec3 var1, LimbState var2);

   void drawLimb(Bone var1, Bone var2, Bone var3);

   void underFoot(LimbState var1, LimbTrace var2);

   long clockStart();

   void clockEnd(long var1);
}

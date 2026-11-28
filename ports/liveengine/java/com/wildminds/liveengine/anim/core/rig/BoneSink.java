package com.wildminds.liveengine.anim.core.rig;

public interface BoneSink {
   float read(String var1, BoneAxis var2);

   void write(String var1, BoneAxis var2, float var3);

   boolean has(String var1);

   default void bind(Skeleton skeleton) {
   }
}

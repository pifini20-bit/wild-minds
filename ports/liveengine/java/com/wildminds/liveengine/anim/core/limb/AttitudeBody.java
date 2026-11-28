package com.wildminds.liveengine.anim.core.limb;

public interface AttitudeBody {
   int tick();

   int tickOr(int var1);

   Stand stand();

   Object footingKey();

   double x();

   double y();

   double z();

   boolean onFeet();

   boolean onShoulder();

   boolean flownElsewhere();

   void holdNose(float var1);

   double boxWidth();

   boolean hopping();

   boolean catchesFalls();

   LegGait gait();

   long clockStart();

   void clockEnd(long var1);
}

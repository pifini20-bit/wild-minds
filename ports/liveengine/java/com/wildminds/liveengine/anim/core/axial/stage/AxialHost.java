package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.function.UnaryOperator;
import org.joml.Matrix4f;
import com.wildminds.liveengine.anim.core.axial.AxialChain;
import com.wildminds.liveengine.anim.core.math.Box;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.world.GatherCache;

public interface AxialHost {
   int tick();

   double x();

   double y();

   double z();

   double xo();

   double yo();

   double zo();

   boolean descending();

   Box box();

   boolean creature();

   boolean asleep();

   boolean flying();

   boolean grounded();

   boolean aquatic();

   double flowSpeed();

   double waterTopSpeed();

   default AxialChain.Breeze breeze() {
      return null;
   }

   default double crab(float partialTick) {
      return 0.0;
   }

   default double crabBow() {
      return 0.1;
   }

   default double crabTail() {
      return 0.5;
   }

   UnaryOperator<Vec3> groundRide();

   Double partWidth(String var1);

   double terrainPitchRadians();

   double rollRadians();

   boolean footed();

   float footYaw(float var1);

   Matrix4f modelToStand();

   boolean turns();

   Vec3 omega(int var1);

   double chainSupport(double var1, double var3, double var5, double var7);

   double submerged(Vec3 var1, double var2);

   boolean watching();

   void sample(String var1, AxialChain var2, AxialChain.Params var3, double[] var4, double var5);

   long clockStart();

   void clockEnd(AxialHost.Clock var1, long var2);

   public interface Blocks extends GatherCache.Source {
      void begin(Box var1);
   }

   public static enum Clock {
      DRIVE,
      STEP,
      AIM;
   }
}

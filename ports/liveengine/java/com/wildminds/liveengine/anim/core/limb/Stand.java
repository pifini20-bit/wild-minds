package com.wildminds.liveengine.anim.core.limb;

import java.util.function.UnaryOperator;
import com.wildminds.liveengine.anim.core.math.Vec3;

public interface Stand {
   double x();

   double y();

   double z();

   double yo();

   Vec3 groundOld();

   float yaw();

   float yawO();

   boolean onGround();

   boolean held(double var1);

   double height();

   Ground ground();

   boolean reaches();

   UnaryOperator<Vec3> ride();

   UnaryOperator<Vec3> rideBetween(float var1);

   Vec3 toWorld(Vec3 var1);

   default Vec3 position() {
      return new Vec3(this.x(), this.y(), this.z());
   }
}

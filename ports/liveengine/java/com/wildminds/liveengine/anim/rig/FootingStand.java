package com.wildminds.liveengine.anim.rig;

import java.util.function.UnaryOperator;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.core.limb.Ground;
import com.wildminds.liveengine.anim.core.limb.Stand;

public final class FootingStand implements Stand {
   private final Footing footing;
   private final Ground ground;

   private FootingStand(Footing footing, final Entity entity) {
      this.footing = footing;
      final GroundOracle oracle = footing.oracle();
      this.ground = new Ground() {
         @Override
         public com.wildminds.liveengine.anim.core.math.Vec3 along(
            com.wildminds.liveengine.anim.core.math.Vec3 from, com.wildminds.liveengine.anim.core.math.Vec3 to
         ) {
            Vec3 hit = oracle.along(entity, FootingStand.mc(from), FootingStand.mc(to));
            return hit == null ? null : FootingStand.core(hit);
         }

         @Override
         public boolean inside(double x, double y, double z) {
            return oracle.inside(entity, x, y, z);
         }

         @Override
         public double surfaceAbove(double x, double z, double fromY, double upMax) {
            return oracle.surfaceAbove(entity, x, z, fromY, upMax);
         }

         @Override
         public double column(double x, double z, double top, double down) {
            return oracle.column(entity, x, z, top, down);
         }

         @Override
         public double probe(double x, double z, double startY, double upMax, double down) {
            return oracle.probe(entity, x, z, startY, upMax, down);
         }

         @Override
         public boolean missedHigh(double x, double z, double startY) {
            return oracle.missedHigh(entity, x, z, startY);
         }

         @Override
         public double edge(double x0, double z0, double x1, double z1, double surfaceY) {
            return oracle.edge(entity, x0, z0, x1, z1, surfaceY);
         }

         @Override
         public double overhead(double x, double z, double fromY, double up) {
            return oracle.overhead(entity, x, z, fromY, up);
         }
      };
   }

   public static Stand of(Footing footing, Entity entity) {
      return new FootingStand(footing, entity);
   }

   public static Vec3 mc(com.wildminds.liveengine.anim.core.math.Vec3 v) {
      return new Vec3(v.x, v.y, v.z);
   }

   public static com.wildminds.liveengine.anim.core.math.Vec3 core(Vec3 v) {
      return new com.wildminds.liveengine.anim.core.math.Vec3(v.x, v.y, v.z);
   }

   private static UnaryOperator<com.wildminds.liveengine.anim.core.math.Vec3> core(UnaryOperator<Vec3> op) {
      return op == null ? null : p -> core(op.apply(mc(p)));
   }

   @Override
   public double x() {
      return this.footing.x();
   }

   @Override
   public double y() {
      return this.footing.y();
   }

   @Override
   public double z() {
      return this.footing.z();
   }

   @Override
   public double yo() {
      return this.footing.yo();
   }

   @Override
   public com.wildminds.liveengine.anim.core.math.Vec3 groundOld() {
      return core(this.footing.groundOld());
   }

   @Override
   public float yaw() {
      return this.footing.yaw();
   }

   @Override
   public float yawO() {
      return this.footing.yawO();
   }

   @Override
   public boolean onGround() {
      return this.footing.onGround();
   }

   @Override
   public boolean held(double drop) {
      return this.footing.held(drop);
   }

   @Override
   public double height() {
      return this.footing.height();
   }

   @Override
   public Ground ground() {
      return this.ground;
   }

   @Override
   public boolean reaches() {
      return this.footing.reaches();
   }

   @Override
   public UnaryOperator<com.wildminds.liveengine.anim.core.math.Vec3> ride() {
      return core(this.footing.ride());
   }

   @Override
   public UnaryOperator<com.wildminds.liveengine.anim.core.math.Vec3> rideBetween(float partial) {
      return core(this.footing.rideBetween(partial));
   }

   @Override
   public com.wildminds.liveengine.anim.core.math.Vec3 toWorld(com.wildminds.liveengine.anim.core.math.Vec3 point) {
      return core(this.footing.toWorld(mc(point)));
   }

   @Override
   public com.wildminds.liveengine.anim.core.math.Vec3 position() {
      return core(this.footing.position());
   }
}

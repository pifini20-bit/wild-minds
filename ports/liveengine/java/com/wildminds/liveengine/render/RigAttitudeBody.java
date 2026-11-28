package com.wildminds.liveengine.render;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import com.wildminds.liveengine.anim.core.limb.AttitudeBody;
import com.wildminds.liveengine.anim.core.limb.LegGait;
import com.wildminds.liveengine.anim.core.limb.Stand;
import com.wildminds.liveengine.anim.rig.Footing;
import com.wildminds.liveengine.anim.rig.FootingStand;
import com.wildminds.liveengine.anim.rig.RiggedBody;
import com.wildminds.liveengine.body.state.TransportMode;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.LimbReachComponent;
import com.wildminds.liveengine.util.PerfClock;

final class RigAttitudeBody implements AttitudeBody {
   private static final PerfClock.Section CLOCK_PROBE = PerfClock.client("rig.attitude.probe");
   private final FaunaBase fauna;
   private final RiggedBody body;
   private final Entity entity;
   private final Footing footing;

   RigAttitudeBody(RiggedBody body, Entity entity) {
      this.body = body;
      this.entity = entity;
      this.fauna = body instanceof FaunaBase f ? f : null;
      this.footing = this.fauna != null ? this.fauna.footing() : (entity == null ? null : body.animFooting());
   }

   @Override
   public int tick() {
      return this.entity.tickCount;
   }

   @Override
   public int tickOr(int fallback) {
      return this.entity != null ? this.entity.tickCount : fallback;
   }

   @Override
   public Stand stand() {
      return this.footing == null ? null : FootingStand.of(this.footing, this.entity);
   }

   @Override
   public Object footingKey() {
      return this.footing;
   }

   @Override
   public double x() {
      return this.entity != null ? this.entity.getX() : 0.0;
   }

   @Override
   public double y() {
      return this.entity != null ? this.entity.getY() : 0.0;
   }

   @Override
   public double z() {
      return this.entity != null ? this.entity.getZ() : 0.0;
   }

   @Override
   public boolean onFeet() {
      return this.fauna == null
         ? this.body.animGrounded() && (this.entity == null || !this.entity.isPassenger() && RigLod.of(this.entity).legsActive())
         : !this.fauna.isFlying()
            && !this.fauna.isPassenger()
            && (this.fauna.getTransportMode() == TransportMode.GROUNDED || this.fauna.isClimbing())
            && RigLod.of(this.fauna).legsActive();
   }

   @Override
   public boolean onShoulder() {
      return this.fauna.getVehicle() instanceof Player && RigLod.of(this.fauna).legsActive();
   }

   @Override
   public boolean flownElsewhere() {
      return this.fauna.isFlying() && !this.fauna.isControlledByLocalInstance();
   }

   @Override
   public void holdNose(float degrees) {
      this.fauna.setXRot(degrees);
      this.fauna.xRotO = degrees;
   }

   @Override
   public double boxWidth() {
      return this.fauna.getBbWidth();
   }

   @Override
   public boolean hopping() {
      return this.fauna.hopping();
   }

   @Override
   public boolean catchesFalls() {
      return this.fauna.canFly() && !this.fauna.isInWater();
   }

   @Override
   public LegGait gait() {
      LimbReachComponent limbs = this.entity instanceof FaunaBase f ? LimbReachComponent.of(f) : null;
      return limbs == null ? LegGait.NONE : limbs.gait();
   }

   @Override
   public long clockStart() {
      return CLOCK_PROBE.start();
   }

   @Override
   public void clockEnd(long start) {
      CLOCK_PROBE.end(start);
   }
}

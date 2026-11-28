package com.wildminds.liveengine.render;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import com.wildminds.liveengine.anim.core.axial.AxialChain;
import com.wildminds.liveengine.anim.core.axial.stage.AxialHost;
import com.wildminds.liveengine.anim.core.math.Box;
import com.wildminds.liveengine.anim.core.math.GameMath;
import com.wildminds.liveengine.anim.rig.BlockChanges;
import com.wildminds.liveengine.anim.rig.BlockSampler;
import com.wildminds.liveengine.anim.rig.Footing;
import com.wildminds.liveengine.anim.rig.LevelGroundOracle;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.body.BodyPlan;
import com.wildminds.liveengine.body.PartSpec;
import com.wildminds.liveengine.body.locomotion.WaterEngine;
import com.wildminds.liveengine.body.physics.PhysicsSheet;
import com.wildminds.liveengine.body.state.TransportMode;
import com.wildminds.liveengine.body.stats.FaunaStatSheet;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaFlightRotationComponent;
import com.wildminds.liveengine.config.WindSettings;
import com.wildminds.liveengine.interop.Winds;
import com.wildminds.liveengine.util.PerfClock;

final class AxialGame implements AxialHost {
   private RigFrame frame;
   private Entity self;
   private FaunaBase body;
   private BodyPlan plan;
   private static final PerfClock.Section CLOCK_DRIVE = PerfClock.client("rig.axial.drive");
   private static final PerfClock.Section CLOCK_STEP = PerfClock.client("rig.axial.step");
   private static final PerfClock.Section CLOCK_AIM = PerfClock.client("rig.axial.aim");
   private static final PerfClock.Section CLOCK_GATHER = PerfClock.client("rig.axial.gather");

   AxialGame bind(RigFrame frame, Entity self, FaunaBase body, BodyPlan plan) {
      this.frame = frame;
      this.self = self;
      this.body = body;
      this.plan = plan;
      return this;
   }

   static com.wildminds.liveengine.anim.core.math.Vec3 fromGame(Vec3 v) {
      return new com.wildminds.liveengine.anim.core.math.Vec3(v.x, v.y, v.z);
   }

   AxialHost.Blocks blocks() {
      final BlockSampler sampler = new BlockSampler();
      return new AxialHost.Blocks() {
         @Override
         public void begin(Box window) {
            sampler.begin(AxialGame.this.self, window);
         }

         @Override
         public List<Box> gather(Box region) {
            long gatherClock = AxialGame.CLOCK_GATHER.start();
            List<Box> boxes = sampler.gather(region);
            AxialGame.CLOCK_GATHER.end(gatherClock);
            return boxes;
         }

         @Override
         public long mark() {
            return BlockChanges.mark();
         }

         @Override
         public boolean changedSince(Box region, long mark) {
            return BlockChanges.changedSince(
               mark,
               GameMath.floor(region.minX - 1.0E-7) - 1,
               GameMath.floor(region.minY - 1.0E-7) - 1,
               GameMath.floor(region.minZ - 1.0E-7) - 1,
               GameMath.floor(region.maxX + 1.0E-7) + 1,
               GameMath.floor(region.maxY + 1.0E-7) + 1,
               GameMath.floor(region.maxZ + 1.0E-7) + 1
            );
         }

         @Override
         public boolean lastGatherVolatile() {
            return sampler.lastGatherVolatile();
         }

         @Override
         public boolean lastGatherContextual() {
            return sampler.lastGatherContextual();
         }
      };
   }

   @Override
   public int tick() {
      return this.self.tickCount;
   }

   @Override
   public double x() {
      return this.self.getX();
   }

   @Override
   public double y() {
      return this.self.getY();
   }

   @Override
   public double z() {
      return this.self.getZ();
   }

   @Override
   public double xo() {
      return this.self.xo;
   }

   @Override
   public double yo() {
      return this.self.yo;
   }

   @Override
   public double zo() {
      return this.self.zo;
   }

   @Override
   public boolean descending() {
      return this.self.isDescending();
   }

   @Override
   public Box box() {
      AABB b = this.self.getBoundingBox();
      return new Box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
   }

   @Override
   public boolean creature() {
      return this.body != null;
   }

   @Override
   public boolean asleep() {
      return this.body.asleep();
   }

   @Override
   public boolean flying() {
      return this.body.isFlying();
   }

   @Override
   public boolean grounded() {
      return this.body == null ? this.self.onGround() : this.body.getTransportMode() == TransportMode.GROUNDED || this.body.isClimbing();
   }

   @Override
   public boolean aquatic() {
      return this.body.isAquatic();
   }

   @Override
   public double flowSpeed() {
      return this.body == null ? Double.POSITIVE_INFINITY : Math.max(0.15F, this.body.getAttributeValue(Attributes.FLYING_SPEED));
   }

   @Override
   public double waterTopSpeed() {
      FaunaStatSheet stats = this.body.getStatSheet();
      return stats == null ? 1.0 : Math.max(0.001, (double)WaterEngine.topSpeed(this.body, stats));
   }

   @Override
   public AxialChain.Breeze breeze() {
      if (this.self == null) {
         return null;
      } else {
         double sway = WindSettings.now().sway();
         if (!(sway > 0.0)) {
            return null;
         } else {
            Vec3 air = Winds.air(this.self.level(), this.self.getX(), this.self.getY() + this.self.getBbHeight() * 0.5, this.self.getZ());
            if (air.lengthSqr() < 1.0E-12) {
               return null;
            } else {
               PhysicsSheet.Chains c = this.wind().chains();
               return new AxialChain.Breeze(fromGame(air), c.grip() * sway, c.swell(), c.side(), c.up(), c.rate(), c.lag());
            }
         }
      }
   }

   @Override
   public double crab(float partialTick) {
      if (this.body == null) {
         return 0.0;
      } else {
         FaunaFlightRotationComponent rotation = this.body.componentRegistry.get(FaunaFlightRotationComponent.class);
         return rotation == null ? 0.0 : rotation.windLean(partialTick)[1];
      }
   }

   @Override
   public double crabBow() {
      return this.wind().crabLine().bow();
   }

   @Override
   public double crabTail() {
      return this.wind().crabLine().tail();
   }

   private PhysicsSheet.Wind wind() {
      return PhysicsSheet.loaded() ? PhysicsSheet.of(this.self).wind() : PhysicsSheet.Wind.DEFAULT;
   }

   @Override
   public UnaryOperator<com.wildminds.liveengine.anim.core.math.Vec3> groundRide() {
      UnaryOperator<Vec3> ride = this.body.groundRide();
      return ride == null ? null : p -> fromGame(ride.apply(new Vec3(p.x, p.y, p.z)));
   }

   @Override
   public Double partWidth(String bone) {
      if (this.plan == null) {
         return null;
      } else {
         for (PartSpec part : this.plan.parts()) {
            if (part.bone().equals(bone)) {
               return (double)part.width();
            }
         }

         return null;
      }
   }

   @Override
   public double terrainPitchRadians() {
      return AttitudePass.terrainPitchRadians(this.body);
   }

   @Override
   public double rollRadians() {
      return AttitudePass.rollRadians(this.body);
   }

   @Override
   public boolean footed() {
      return this.frame.footing() != null;
   }

   @Override
   public float footYaw(float partialTick) {
      Footing foot = this.frame.footing();
      return GameMath.rotLerp(partialTick, foot.yawO(), foot.yaw());
   }

   @Override
   public Matrix4f modelToStand() {
      return this.frame.modelToStand();
   }

   @Override
   public boolean turns() {
      return this.body.componentRegistry.get(FaunaFlightRotationComponent.class) != null;
   }

   @Override
   public com.wildminds.liveengine.anim.core.math.Vec3 omega(int ticksBack) {
      return fromGame(this.body.componentRegistry.get(FaunaFlightRotationComponent.class).getLocalOmegaAtLag(ticksBack, 0.0F));
   }

   @Override
   public double chainSupport(double x, double z, double y, double down) {
      return LevelGroundOracle.INSTANCE.chainSupport(this.self, x, z, y, down);
   }

   @Override
   public double submerged(com.wildminds.liveengine.anim.core.math.Vec3 centre, double r) {
      Level level = this.self.level();
      BlockPos at = BlockPos.containing(centre.x, centre.y, centre.z);
      FluidState here = level.getFluidState(at);
      double surface;
      if (here.is(FluidTags.WATER)) {
         surface = level.getFluidState(at.above()).is(FluidTags.WATER) ? at.getY() + 2.0 : at.getY() + here.getHeight(level, at);
      } else {
         BlockPos below = at.below();
         FluidState under = level.getFluidState(below);
         if (!under.is(FluidTags.WATER)) {
            return 0.0;
         }

         surface = below.getY() + under.getHeight(level, below);
      }

      double radius = Math.max(0.001, r);
      return Math.max(0.0, Math.min(1.0, (surface - (centre.y - radius)) / (2.0 * radius)));
   }

   @Override
   public boolean watching() {
      return ChainWatch.watching(this.self.getId());
   }

   @Override
   public void sample(String key, AxialChain chain, AxialChain.Params params, double[] inside, double clipMax) {
      ChainWatch.sample(this.self.tickCount, key, chain, params, inside, clipMax, 0.0, RigLod.of(this.self).name());
   }

   @Override
   public long clockStart() {
      return System.nanoTime();
   }

   @Override
   public void clockEnd(AxialHost.Clock section, long start) {
      switch (section) {
         case DRIVE:
            CLOCK_DRIVE.end(start);
            break;
         case STEP:
            CLOCK_STEP.end(start);
            break;
         case AIM:
            CLOCK_AIM.end(start);
      }
   }
}

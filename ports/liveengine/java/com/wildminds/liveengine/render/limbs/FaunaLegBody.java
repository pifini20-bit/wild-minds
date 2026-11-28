package com.wildminds.liveengine.render.limbs;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import com.wildminds.liveengine.anim.core.limb.Attitude;
import com.wildminds.liveengine.anim.core.limb.LegBody;
import com.wildminds.liveengine.anim.core.limb.LegProbe;
import com.wildminds.liveengine.anim.core.limb.LimbRig;
import com.wildminds.liveengine.anim.core.limb.LimbState;
import com.wildminds.liveengine.anim.core.limb.LimbTrace;
import com.wildminds.liveengine.anim.core.limb.Stand;
import com.wildminds.liveengine.anim.core.math.Box;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.world.GatherCache;
import com.wildminds.liveengine.anim.core.world.Penetration;
import com.wildminds.liveengine.anim.rig.BlockSampler;
import com.wildminds.liveengine.anim.rig.FootingStand;
import com.wildminds.liveengine.anim.rig.LevelGroundOracle;
import com.wildminds.liveengine.body.anim.DriveStage;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.debug.client.FaunaLayers;
import com.wildminds.liveengine.render.AttitudePass;
import com.wildminds.liveengine.render.BonePalettes;
import com.wildminds.liveengine.util.PerfClock;

public final class FaunaLegBody implements LegBody, LegProbe {
   private static final PerfClock.Section CLOCK_PROBE = PerfClock.client("rig.limbs.probe");
   private static final Map<LimbState, GatherCache> GATHERS = new WeakHashMap<>();
   private final FaunaBase body;
   private final Stand stand;

   public FaunaLegBody(FaunaBase body) {
      this.body = body;
      this.stand = FootingStand.of(body.footing(), body);
   }

   @Override
   public int tick() {
      return this.body.tickCount;
   }

   @Override
   public int id() {
      return this.body.getId();
   }

   @Override
   public String transport() {
      return String.valueOf(this.body.getStateContext().getTransportMode());
   }

   @Override
   public Stand stand() {
      return this.stand;
   }

   @Override
   public boolean stepsAllowed() {
      return this.body.animStepsAllowed();
   }

   @Override
   public boolean stepsMoving() {
      return this.body.animStepsMoving();
   }

   @Override
   public boolean clipSteps() {
      return DriveStage.clipSteps(this.body);
   }

   @Override
   public Map<String, Double> gaitWeights() {
      return DriveStage.gaitWeights(this.body);
   }

   @Override
   public Set<String> limbsOff() {
      Set<String> off = this.body.getStateContext().getBindingResolver().limbsOff();
      Set<String> drive = DriveStage.limbsOff(this.body);
      if (drive.isEmpty()) {
         return off;
      } else if (off.isEmpty()) {
         return drive;
      } else {
         Set<String> both = new HashSet<>(off);
         both.addAll(drive);
         return both;
      }
   }

   @Override
   public Attitude.Applied attitude() {
      return AttitudePass.applied(this.body);
   }

   @Override
   public Map<String, float[]> bodyWrites() {
      return AttitudePass.bodyWrites(this.body);
   }

   @Override
   public double terrainPitch() {
      return AttitudePass.terrainPitchRadians(this.body);
   }

   @Override
   public double terrainRoll() {
      return AttitudePass.terrainRollRadians(this.body);
   }

   @Override
   public LegProbe probe() {
      return this;
   }

   @Override
   public boolean drawing() {
      return FaunaLayers.drawing(FaunaLayers.RIG);
   }

   @Override
   public boolean watching() {
      return LimbWatch.watching(this.body.getId());
   }

   @Override
   public void sample(LimbRig rig) {
      LimbWatch.sample(this.body, rig);
   }

   @Override
   public String snapshot(LimbRig rig) {
      return LimbReadout.snapshot(rig);
   }

   @Override
   public Vec3 drawnFoot(String bone, Vec3 drawn) {
      net.minecraft.world.phys.Vec3 at = BonePalettes.worldPosition(this.body.getId(), bone, FootingStand.mc(drawn));
      return at == null ? null : FootingStand.core(at);
   }

   @Override
   public void drawFoot(Vec3 home, LimbState st) {
      LimbReadout.drawFoot(this.body.getId(), home, st);
   }

   @Override
   public void drawLimb(Bone root, Bone mid, Bone eff) {
      LimbReadout.collectDebugLines(this.body.getId(), FootingStand.core(this.body.position()), root, mid, eff);
   }

   @Override
   public void underFoot(LimbState st, LimbTrace tr) {
      double hw = 0.25;
      Box around = new Box(tr.rendered.x - hw, tr.rendered.y - 0.1, tr.rendered.z - hw, tr.rendered.x + hw, tr.rendered.y + 0.1, tr.rendered.z + hw);
      GatherCache gathers = GATHERS.computeIfAbsent(st, s -> new GatherCache(1));
      tr.renderedInside = Penetration.overlaps(
         tr.rendered, hw - 1.0E-6, 0.05, gathers.boxes(0, this.body.tickCount, around, region -> BlockSampler.blocks(this.body, region))
      );
      tr.groundUnderRendered = LevelGroundOracle.INSTANCE.column(this.body, tr.rendered.x, tr.rendered.z, tr.rendered.y + 0.05, 8.0);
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

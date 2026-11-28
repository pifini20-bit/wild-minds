package com.wildminds.liveengine.chassis.component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.limb.GaitSpec;
import com.wildminds.liveengine.anim.core.limb.LegGait;
import com.wildminds.liveengine.anim.core.limb.LegReach;
import com.wildminds.liveengine.anim.core.limb.Limb;
import com.wildminds.liveengine.anim.core.limb.LimbDebug;
import com.wildminds.liveengine.anim.core.limb.LimbDef;
import com.wildminds.liveengine.anim.core.limb.LimbRig;
import com.wildminds.liveengine.anim.core.molang.SpringChannelSpec;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.FootingStand;
import com.wildminds.liveengine.anim.rig.RiggedBody;
import com.wildminds.liveengine.anim.rig.StepsSpec;
import com.wildminds.liveengine.body.grip.GripGeometry;
import com.wildminds.liveengine.body.grip.GripSpec;
import com.wildminds.liveengine.body.state.TransportMode;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.AttitudePass;
import com.wildminds.liveengine.render.limbs.FaunaLegBody;
import com.wildminds.liveengine.render.limbs.Footfalls;
import com.wildminds.liveengine.render.limbs.GripSolver;

public class LimbReachComponent implements IFaunaComponent {
   private FaunaBase body;
   private LimbRig rig;
   private StepsSpec walkSteps;
   private StepsSpec walkStepsFrom;
   private GripSpec walkStepsGrip;
   private LimbRig gripRig;
   private GripSpec gripFor;
   private StepsSpec gripSteps;
   private Skeleton lastSkeleton;

   public static LimbReachComponent of(FaunaBase body) {
      return body == null ? null : body.componentRegistry.get(LimbReachComponent.class);
   }

   public static LimbReachComponent of(RiggedBody body) {
      if (body instanceof FaunaBase fauna) {
         return of(fauna);
      } else {
         return body != null && body.animLimbReach() instanceof LimbReachComponent rc ? rc : null;
      }
   }

   public LegGait gait() {
      return this.rig == null ? LegGait.NONE : this.rig.gait;
   }

   public double[] footWatch(String limbName) {
      if (this.rig != null) {
         for (Limb L : this.rig.limbs) {
            if (L.def.name().equals(limbName)) {
               return new double[]{L.st.footTarget == null ? Double.NaN : L.st.footTarget.y, L.st.groundY};
            }
         }
      }

      return new double[]{Double.NaN, Double.NaN};
   }

   public void armTrace(Consumer<String> sink) {
      if (this.rig == null) {
         sink.accept("no limb has been placed for this entity");
      } else {
         this.rig.traceSink = sink;
      }
   }

   @Override
   public void onAttach(FaunaBase host) {
      this.body = host;
   }

   public Skeleton lastSkeleton() {
      return this.lastSkeleton;
   }

   public List<String> applyGrip(
      Skeleton skeleton, Vec3 drawn, Matrix4f modelToWorld, GripSpec spec, Supplier<GripGeometry.Box> boxOf, float weight, boolean close, float partial
   ) {
      if (this.body.level() != null && this.body.level().isClientSide()) {
         this.lastSkeleton = skeleton;
         if (this.gripFor != spec) {
            this.gripFor = spec;
            List<LimbDef> defs = new ArrayList<>();

            for (GripSpec.Gripper gripper : spec.grippers()) {
               if (gripper.closes()) {
                  defs.add(gripper.def());
               }
            }

            this.gripSteps = new StepsSpec(true, defs, null, GaitSpec.DEFAULT, SpringChannelSpec.EMPTY, List.of(), List.of());
         }

         if (this.gripRig == null) {
            this.gripRig = new LimbRig();
         }

         LegReach.resolve(this.gripRig, skeleton, this.gripSteps.limbs, this.gripSteps.gait);
         Matrix4f toModel = new Matrix4f(modelToWorld).invert();
         return GripSolver.solve(this.body, this.gripRig, skeleton, spec, boxOf, weight, close, drawn, modelToWorld, toModel, partial);
      } else {
         return List.of();
      }
   }

   private StepsSpec withoutGripping(StepsSpec steps, GripSpec grip) {
      if (steps == this.walkStepsFrom && grip == this.walkStepsGrip) {
         return this.walkSteps;
      } else {
         Set<String> gripped = new HashSet<>();

         for (GripSpec.Gripper gripper : grip.grippers()) {
            if (gripper.closes()) {
               gripped.addAll(gripper.limb());
            }
         }

         List<LimbDef> kept = new ArrayList<>();

         for (LimbDef limb : steps.limbs) {
            if (!gripped.contains(limb.root()) && !gripped.contains(limb.mid()) && !gripped.contains(limb.foot())) {
               kept.add(limb);
            }
         }

         this.walkStepsFrom = steps;
         this.walkStepsGrip = grip;
         this.walkSteps = kept.size() == steps.limbs.size()
            ? steps
            : new StepsSpec(steps.enabled, kept, steps.attitude, steps.gait, steps.gaits, steps.body, steps.turn, steps.problems());
         return this.walkSteps;
      }
   }

   public List<String> applyReach(Skeleton skeleton, Vec3 drawn, Matrix4f modelToWorld, float partialTick) {
      if (this.body.level() != null && this.body.level().isClientSide()) {
         this.lastSkeleton = skeleton;
         if (this.body.getStateContext().getTransportMode() != TransportMode.GROUNDED && !this.body.isClimbing()) {
            return List.of();
         } else if (AttitudePass.dropping(this.body)) {
            return List.of();
         } else {
            StepsSpec steps = this.body.animSteps();
            if (!steps.isEmpty() && steps.enabled) {
               if (this.rig == null) {
                  this.rig = new LimbRig();
               }

               GripComponent grip = this.body.grip();
               if (grip != null && grip.shownWeight(partialTick) > 0.0F) {
                  steps = this.withoutGripping(steps, grip.spec());
               }

               List<String> touched = LegReach.apply(
                  new FaunaLegBody(this.body), this.rig, skeleton, steps.limbs, steps.gait, steps.gaits, FootingStand.core(drawn), modelToWorld, partialTick
               );
               Footfalls.tick(this.body, this.rig);
               return touched;
            } else {
               return List.of();
            }
         }
      } else {
         return List.of();
      }
   }

   static {
      Logger logger = Logs.get("STEPS");
      LimbDebug.info = logger::debug;
      LimbDebug.warning = logger::warn;
   }
}

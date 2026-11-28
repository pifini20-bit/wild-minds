package com.wildminds.liveengine.render;

import java.util.List;
import org.joml.Matrix3f;
import com.wildminds.liveengine.anim.core.axial.stage.LookStage;
import com.wildminds.liveengine.anim.rig.RigFrame;
import com.wildminds.liveengine.anim.rig.RigPass;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.FaunaHeadTrackingSystem;
import com.wildminds.liveengine.chassis.component.FaunaFlightRotationComponent;

final class AxialLook implements RigPass {
   @Override
   public String name() {
      return "look";
   }

   @Override
   public void solve(RigFrame frame) {
      FaunaBase body = (FaunaBase)frame.body;
      List<String> roots = frame.spec.chain("root");
      LookStage.solve(
         new AxialLook.Tracker(body, body.getHeadTrackingSystem()),
         frame.skeleton,
         frame.write,
         frame.spec.chain("neck"),
         frame.spec.chain("head"),
         frame.spec.prefixes(),
         roots.isEmpty() ? null : roots.get(0),
         frame.spec.axial().look(),
         frame.partialTick
      );
   }

   static float flightPitchDegrees(FaunaBase body, float partial) {
      if (!body.inThreeDMedium()) {
         return 0.0F;
      } else {
         FaunaFlightRotationComponent rotComp = body.componentRegistry.get(FaunaFlightRotationComponent.class);
         if (rotComp == null) {
            return 0.0F;
         } else {
            Matrix3f m = new Matrix3f().set(rotComp.getRenderOrientation(partial));
            return FaunaFlightRotationComponent.decomposeSwingTwist(m)[0];
         }
      }
   }

   private record Tracker(FaunaBase body, FaunaHeadTrackingSystem tracking) implements LookStage.Body {
      @Override
      public void heads(List<String> prefixes, String head) {
         this.tracking.gazes().heads(prefixes, head);
      }

      @Override
      public float[] angles(String prefix, float partialTick) {
         return this.tracking.gazes().angles(prefix, partialTick);
      }

      @Override
      public float yaw(float partialTick) {
         return this.tracking.lookYaw(partialTick);
      }

      @Override
      public float pitch(float partialTick) {
         return this.tracking.lookPitch(partialTick);
      }

      @Override
      public float groundGaze() {
         return this.tracking.groundGaze();
      }

      @Override
      public void segments(int count) {
         this.tracking.setNeckSegmentCount(count);
      }

      @Override
      public float pitchDegrees(float partialTick) {
         return AttitudePass.pitchDegrees(this.body) + AxialLook.flightPitchDegrees(this.body, partialTick);
      }
   }
}

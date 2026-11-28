package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.LinkedHashMap;
import java.util.Map;
import org.joml.Matrix4f;
import com.wildminds.liveengine.anim.core.axial.AxialChain;
import com.wildminds.liveengine.anim.core.axial.Drives;
import com.wildminds.liveengine.anim.core.rig.Bone;

public final class AxialBody {
   AxialBranch[] branches = new AxialBranch[0];
   final Matrix4f toModel = new Matrix4f();
   Drives drives;
   String[] driveBones = new String[0];
   String[] driveSection = new String[0];
   int drivenTick = Integer.MIN_VALUE;
   double[] gainBefore = new double[0];
   double[] gainNow = new double[0];
   boolean[] driveEased = new boolean[0];
   Bone[] memoBones = new Bone[0];
   float[][] memo = new float[0][];
   Bone[] driveRefs = new Bone[0];
   int[] driveRow = new int[0];
   Bone[] crabBones = new Bone[0];
   double[][] crabShare = new double[0][];

   public Map<String, ChainStatus> status() {
      Map<String, ChainStatus> out = new LinkedHashMap<>();

      for (AxialBranch b : this.branches) {
         AxialChain c = b.chain;
         int contacts = 0;
         int stuck = 0;

         for (int i = 0; i < c.total(); i++) {
            if (c.contact(i)) {
               contacts++;
            }

            if (c.stuck(i)) {
               stuck++;
            }
         }

         double baseCap = b.scaled == null ? 0.0 : b.scaled.bendAt(1);
         out.put(b.key, new ChainStatus(b.muscle, c.flowStiffness(), c.flowShare(), contacts, stuck, c.anchored(), c.baseDeviation(), baseCap, c.worstBend()));
      }

      return out;
   }
}

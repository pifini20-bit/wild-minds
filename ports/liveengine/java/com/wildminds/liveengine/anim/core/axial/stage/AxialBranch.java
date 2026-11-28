package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.axial.AxialChain;
import com.wildminds.liveengine.anim.core.axial.AxialSpec;
import com.wildminds.liveengine.anim.core.axial.HeadSteady;
import com.wildminds.liveengine.anim.core.math.Box;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.world.GatherCache;

final class AxialBranch {
   final AxialChain chain;
   final String key;
   final boolean trunk;
   List<String> names;
   Bone[] bones;
   List<Bone> ancestors;
   int[] anc;
   AxialChain.Params params;
   boolean radiusAuthored;
   AxialChain.Params scaled;
   double scaledFor = Double.NaN;
   AxialChain.Water water;
   AxialChain.Air air;
   AxialSpec.Lift liftSpec = AxialSpec.Lift.DEFAULT;
   Vector3f tipRest;
   Vec3 tipAtStep;
   int steppedTick = Integer.MIN_VALUE;
   UnaryOperator<Vec3> ride;
   int rodeTick = Integer.MIN_VALUE;
   double stepTime = Double.NaN;
   double prevStepTime = Double.NaN;
   double muscle = 1.0;
   double asleep;
   Vector3f[] drawn;
   double drawnTime = Double.NaN;
   Vec3[] animatedAtStep;
   Vec3[] worldAtStep;
   double lift;
   double liftPrev;
   double contextY = Double.NaN;
   boolean contextDescending;
   Quaternionf bodyBefore;
   final HeadSteady head = new HeadSteady();
   final GatherCache gathers;
   final GatherCache liftGathers = new GatherCache(1);
   final List<Box> liftBoxes = new ArrayList<>();
   final AxialHost.Blocks blocks;
   final Vec3[] animated;
   final Vec3[] corrected;
   final Vec3[] current;
   final Vec3[] posed;
   final Matrix4f[] parents;

   AxialBranch(String key, boolean trunk, List<String> names, Bone[] bones, List<Bone> ancestors, int[] anc, AxialHost.Blocks blocks) {
      int count = bones.length;
      this.blocks = blocks;
      this.chain = new AxialChain(count);
      this.gathers = new GatherCache(count + 1);
      this.key = key;
      this.trunk = trunk;
      this.names = names;
      this.bones = bones;
      this.ancestors = ancestors;
      this.anc = anc;
      this.animated = new Vec3[count];
      this.corrected = new Vec3[count + 1];
      this.posed = new Vec3[count + 1];
      this.current = new Vec3[count];
      this.parents = new Matrix4f[count];
   }
}

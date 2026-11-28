package com.wildminds.liveengine.render;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.RigCube;
import com.wildminds.liveengine.anim.core.rig.RigCubes;

public final class RigGeometry {
   private RigGeometry() {
   }

   public static Vector3f farEnd(Bone bone) {
      Model model = ModelAssets.modelOf(bone.skeleton().rig());
      if (model == null) {
         return RigCubes.farEnd(bone.rig());
      } else {
         int b = bone.index();
         return b < model.bones() && model.hasCubes(b) && !Float.isNaN(model.extent(b, 6))
            ? new Vector3f(model.extent(b, 6), model.extent(b, 7), model.extent(b, 8))
            : null;
      }
   }

   public static List<float[]> boxes(Bone bone) {
      List<float[]> out = new ArrayList<>();
      Model model = ModelAssets.modelOf(bone.skeleton().rig());
      if (model == null) {
         Vector3f min = new Vector3f();
         Vector3f max = new Vector3f();

         for (RigCube cube : bone.getCubes()) {
            min.set(Float.MAX_VALUE);
            max.set(-Float.MAX_VALUE);
            RigCubes.bounds(cube, min, max);
            if (min.x <= max.x) {
               out.add(new float[]{min.x, min.y, min.z, max.x, max.y, max.z});
            }
         }

         return out;
      } else {
         int b = bone.index();

         for (int c = 0; c < model.cubes(); c++) {
            if (model.range(c) != 3 && model.boneOf(c) == b) {
               float[] box = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

               for (int f = 0; f < 6; f++) {
                  if ((model.faceMask(c) & 1 << f) != 0) {
                     for (int k = 0; k < 4; k++) {
                        int corner = model.faceCorner(c, f, k);
                        box[0] = Math.min(box[0], model.pointX(corner));
                        box[1] = Math.min(box[1], model.pointY(corner));
                        box[2] = Math.min(box[2], model.pointZ(corner));
                        box[3] = Math.max(box[3], model.pointX(corner));
                        box[4] = Math.max(box[4], model.pointY(corner));
                        box[5] = Math.max(box[5], model.pointZ(corner));
                     }
                  }
               }

               if (box[0] <= box[3]) {
                  out.add(box);
               }
            }
         }

         return out;
      }
   }
}

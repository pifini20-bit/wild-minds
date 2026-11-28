package com.wildminds.liveengine.render.membrane;

import org.joml.Matrix4fc;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.ModelMath;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.render.BonePalettes;

public final class MembraneProfiles {
   private static final Vector3f P1 = new Vector3f();
   private static final Vector3f P2 = new Vector3f();
   private static final Vector3f P4 = new Vector3f();
   private static final Vector3f FA = new Vector3f();
   private static final Vector3f FB = new Vector3f();
   private static final Vector3f FD = new Vector3f();

   private MembraneProfiles() {
   }

   public static Matrix4fc[] rows(BonePalettes.Frame frame) {
      Matrix4fc[] rows = new Matrix4fc[frame.pose().length + frame.helpers().length];

      for (int i = 0; i < frame.pose().length; i++) {
         rows[frame.layout().bone(i).index()] = frame.pose()[i];
      }

      for (int h = 0; h < frame.helpers().length; h++) {
         rows[frame.pose().length + h] = frame.helpers()[h];
      }

      return rows;
   }

   public static float[] heights(FaunaBase body, float partialTick, Model model, Rig rig, BonePalettes.Frame frame) {
      Model.Profile[] profiles = model.profiles();
      if (profiles.length == 0) {
         return null;
      } else {
         Matrix4fc[] rows = rows(frame);
         MembraneFlex.FrameParams f = MembraneFlex.beginFrame(body, partialTick);
         float[] out = new float[profiles.length];

         for (int p = 0; p < profiles.length; p++) {
            Model.Profile profile = profiles[p];
            int cube = profile.cube();
            ModelMath.corner(model, model.cubeCorner(cube, 0), rows, P1);
            ModelMath.corner(model, model.cubeCorner(cube, 1), rows, P2);
            ModelMath.corner(model, model.cubeCorner(cube, 3), rows, P4);
            boolean fold = profile.foldRef() != null;
            if (fold) {
               ModelMath.point(rig, rows, profile.foldRef()[0], FA);
               ModelMath.point(rig, rows, profile.foldRef()[1], FB);
               ModelMath.point(rig, rows, profile.foldRef()[2], FD);
            }

            float h = MembraneFlex.creaseHeight(profile.phase(), profile.restRatio(), P1, P2, P4, fold ? FA : null, fold ? FB : null, fold ? FD : null, f);
            out[p] = h * profile.peakScale();
         }

         return out;
      }
   }
}

package com.wildminds.liveengine.anim.core.axial.stage;

import com.wildminds.liveengine.anim.core.axial.AxialSpec;
import com.wildminds.liveengine.anim.core.math.GameMath;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.RigWrite;

final class AxialDrive {
   private AxialDrive() {
   }

   static void apply(AxialHost host, AxialSpec axial, AxialBody st, RigWrite write, float partialTick, boolean chains) {
      if (st.drives != null && st.drives.size() != 0 && host.creature()) {
         if (host.turns()) {
            boolean grounded = host.grounded();
            int tick = host.tick();
            if (st.drivenTick != tick) {
               int ticks = st.drivenTick == Integer.MIN_VALUE ? 1 : tick - st.drivenTick;
               if (ticks < 0 || ticks > 20) {
                  st.drives.clear();
                  ticks = 1;
               }

               for (int back = ticks - 1; back >= 0; back--) {
                  Vec3 omega = host.omega(Math.min(back, 30));
                  st.drives.step(omega.x, omega.y, omega.z);
               }

               st.drivenTick = tick;

               for (int i = 0; i < st.driveBones.length; i++) {
                  st.gainBefore[i] = st.gainNow[i];
                  double want = gain(st.driveSection[i], axial, grounded, host.aquatic(), chains);
                  st.gainNow[i] = st.driveEased[i] ? st.gainNow[i] + (want - st.gainNow[i]) * 0.35 : want;
               }
            }

            double[] bend = new double[3];

            for (int k = 0; k < st.driveRefs.length; k++) {
               Bone bone = st.driveRefs[k];
               int i = st.driveRow[k];
               double g = st.driveEased[i] ? GameMath.lerp((double)partialTick, st.gainBefore[i], st.gainNow[i]) : st.gainNow[i];
               if (g != 0.0) {
                  st.drives.bend(i, partialTick, bend);
                  bone.setRotX(bone.getRotX() + (float)(bend[0] * g * (float) (Math.PI / 180.0)));
                  bone.setRotY(bone.getRotY() + (float)(bend[1] * g * (float) (Math.PI / 180.0)));
                  bone.setRotZ(bone.getRotZ() + (float)(bend[2] * g * (float) (Math.PI / 180.0)));
                  AxialStage.capture(write, bone.getName());
               }
            }
         }
      }
   }

   private static double gain(String section, AxialSpec axial, boolean grounded, boolean aquatic, boolean chains) {
      boolean chained = !section.equals("spine");
      double fallback = chained && chains && grounded ? 0.0 : 1.0;
      AxialSpec.Gains g = axial.section(section).drive();
      if (g == null) {
         return fallback;
      } else {
         return grounded ? g.ground() : (aquatic ? g.water() : g.air());
      }
   }
}

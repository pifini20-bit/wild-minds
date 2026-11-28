package com.wildminds.liveengine.anim.clip;

import java.util.Arrays;
import com.wildminds.liveengine.anim.core.rig.Pose;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class BoneMemory {
   public static final int ROTATION = 0;
   public static final int POSITION = 1;
   public static final int SCALE = 2;
   private final Skeleton skeleton;
   private final float[] saved;
   private final double[] easeStart;
   private final boolean[] held;
   private final long[] writtenIn;
   private final boolean[] atRest;
   private long frame;

   public BoneMemory(Skeleton skeleton) {
      this.skeleton = skeleton;
      int bones = skeleton.rig().size();
      this.saved = new float[bones * 9];
      this.easeStart = new double[bones * 3];
      this.held = new boolean[bones * 3];
      this.writtenIn = new long[bones * 3];
      this.atRest = new boolean[bones];
      Arrays.fill(this.held, true);
      Arrays.fill(this.writtenIn, -1L);

      for (RigBone bone : skeleton.rig().bones()) {
         int at = bone.index() * 9;
         this.saved[at + 0] = bone.restX();
         this.saved[at + 1] = bone.restY();
         this.saved[at + 2] = bone.restZ();
         this.saved[at + 6] = 1.0F;
         this.saved[at + 7] = 1.0F;
         this.saved[at + 8] = 1.0F;
      }
   }

   public Skeleton skeleton() {
      return this.skeleton;
   }

   public long frame() {
      return this.frame;
   }

   public float saved(int bone, int channel) {
      return this.saved[bone * 9 + channel];
   }

   public void wrote(int bone, int transform, float x, float y, float z) {
      int at = bone * 9 + transform * 3;
      this.saved[at] = x;
      this.saved[at + 1] = y;
      this.saved[at + 2] = z;
      this.held[bone * 3 + transform] = true;
      this.writtenIn[bone * 3 + transform] = this.frame;
   }

   public boolean writtenThisFrame(int bone, int transform) {
      return this.writtenIn[bone * 3 + transform] == this.frame;
   }

   public void settle(double animTime, double resetTicks) {
      Pose pose = this.skeleton.pose();

      for (RigBone bone : this.skeleton.rig().bones()) {
         int i = bone.index();
         int changed = pose.changed(i);
         if (!this.atRest[i] || changed != 0) {
            boolean rotation = this.settle(pose, i, 0, (changed & 1) != 0, animTime, resetTicks, bone.restX(), bone.restY(), bone.restZ());
            boolean position = this.settle(pose, i, 1, (changed & 2) != 0, animTime, resetTicks, 0.0F, 0.0F, 0.0F);
            boolean scale = this.settle(pose, i, 2, (changed & 4) != 0, animTime, resetTicks, 1.0F, 1.0F, 1.0F);
            this.atRest[i] = rotation && position && scale;
            pose.changed(i, 0);
         }
      }

      this.frame++;
   }

   private boolean settle(Pose pose, int bone, int transform, boolean changed, double animTime, double resetTicks, float restX, float restY, float restZ) {
      if (changed) {
         return false;
      } else {
         int slot = bone * 3 + transform;
         if (this.held[slot]) {
            this.held[slot] = false;
            this.easeStart[slot] = animTime;
         }

         double done = Math.min((animTime - this.easeStart[slot]) / resetTicks, 1.0);
         int at = bone * 9 + transform * 3;
         pose.set(bone, transform * 3, (float)(this.saved[at] + (restX - this.saved[at]) * done));
         pose.set(bone, transform * 3 + 1, (float)(this.saved[at + 1] + (restY - this.saved[at + 1]) * done));
         pose.set(bone, transform * 3 + 2, (float)(this.saved[at + 2] + (restZ - this.saved[at + 2]) * done));
         if (done >= 1.0) {
            this.saved[at] = pose.get(bone, transform * 3);
            this.saved[at + 1] = pose.get(bone, transform * 3 + 1);
            this.saved[at + 2] = pose.get(bone, transform * 3 + 2);
            return true;
         } else {
            return false;
         }
      }
   }
}

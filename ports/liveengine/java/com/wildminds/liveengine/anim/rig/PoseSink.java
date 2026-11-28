package com.wildminds.liveengine.anim.rig;

import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.BoneSink;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class PoseSink implements BoneSink {
   private Skeleton skeleton;

   @Override
   public void bind(Skeleton skeleton) {
      this.skeleton = skeleton;
   }

   @Override
   public boolean has(String bone) {
      return this.skeleton != null && this.skeleton.rig().indexOf(bone) >= 0;
   }

   @Override
   public float read(String bone, BoneAxis axis) {
      int index = this.skeleton == null ? -1 : this.skeleton.rig().indexOf(bone);
      return index < 0 ? 0.0F : this.skeleton.pose().get(index, axis.ordinal());
   }

   @Override
   public void write(String bone, BoneAxis axis, float value) {
      int index = this.skeleton == null ? -1 : this.skeleton.rig().indexOf(bone);
      if (index >= 0) {
         this.skeleton.pose().set(index, axis.ordinal(), value);
      }
   }

   static {
      if (BoneAxis.ROT_X.ordinal() != 0 || BoneAxis.POS_X.ordinal() != 3 || BoneAxis.SCALE_Z.ordinal() != 8 || BoneAxis.COUNT != 9) {
         throw new IllegalStateException("BoneAxis and Pose disagree on the channel order");
      }
   }
}

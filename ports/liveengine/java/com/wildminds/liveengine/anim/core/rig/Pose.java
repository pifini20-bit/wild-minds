package com.wildminds.liveengine.anim.core.rig;

import java.util.Arrays;

public final class Pose {
   public static final int ROT_X = 0;
   public static final int ROT_Y = 1;
   public static final int ROT_Z = 2;
   public static final int POS_X = 3;
   public static final int POS_Y = 4;
   public static final int POS_Z = 5;
   public static final int SCALE_X = 6;
   public static final int SCALE_Y = 7;
   public static final int SCALE_Z = 8;
   public static final int CHANNELS = 9;
   private final Rig rig;
   private final float[] values;
   private final boolean[] written;
   private final byte[] changed;
   public static final int CHANGED_ROTATION = 1;
   public static final int CHANGED_POSITION = 2;
   public static final int CHANGED_SCALE = 4;

   public Pose(Rig rig) {
      this.rig = rig;
      this.values = new float[rig.size() * 9];
      this.written = new boolean[this.values.length];
      this.changed = new byte[rig.size()];
      this.rest();
   }

   public Rig rig() {
      return this.rig;
   }

   public float get(int bone, int channel) {
      return this.values[bone * 9 + channel];
   }

   public void set(int bone, int channel, float value) {
      int at = bone * 9 + channel;
      this.values[at] = value;
      this.written[at] = true;
      this.changed[bone] = (byte)(this.changed[bone] | (byte)(channel < 3 ? 1 : (channel < 6 ? 2 : 4)));
   }

   public void put(int bone, int channel, float value) {
      this.values[bone * 9 + channel] = value;
   }

   public boolean written(int bone, int channel) {
      return this.written[bone * 9 + channel];
   }

   public void clearWritten() {
      Arrays.fill(this.written, false);
   }

   public int changed(int bone) {
      return this.changed[bone];
   }

   public void changed(int bone, int bits) {
      this.changed[bone] = (byte)bits;
   }

   public void rest() {
      for (RigBone bone : this.rig.bones()) {
         int at = bone.index() * 9;
         this.values[at + 0] = bone.restX();
         this.values[at + 1] = bone.restY();
         this.values[at + 2] = bone.restZ();
         this.values[at + 3] = 0.0F;
         this.values[at + 4] = 0.0F;
         this.values[at + 5] = 0.0F;
         this.values[at + 6] = 1.0F;
         this.values[at + 7] = 1.0F;
         this.values[at + 8] = 1.0F;
      }
   }

   public void copyFrom(Pose other) {
      if (other.rig != this.rig) {
         throw new IllegalArgumentException("a pose of another rig");
      } else {
         System.arraycopy(other.values, 0, this.values, 0, this.values.length);
         System.arraycopy(other.written, 0, this.written, 0, this.written.length);
         System.arraycopy(other.changed, 0, this.changed, 0, this.changed.length);
      }
   }
}

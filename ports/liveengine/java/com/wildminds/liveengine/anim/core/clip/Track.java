package com.wildminds.liveengine.anim.core.clip;

public record Track(String bone, Channel[] channels) {
   public static final int ROTATION = 0;
   public static final int POSITION = 3;
   public static final int SCALE = 6;

   public Channel channel(int index) {
      return this.channels[index];
   }

   public boolean rotates() {
      return !this.channels[0].isEmpty();
   }

   public boolean moves() {
      return !this.channels[3].isEmpty();
   }

   public boolean scales() {
      return !this.channels[6].isEmpty();
   }

   public double length() {
      double length = 0.0;

      for (Channel c : this.channels) {
         length = Math.max(length, c.totalLength());
      }

      return length;
   }
}

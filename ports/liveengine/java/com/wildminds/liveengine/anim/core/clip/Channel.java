package com.wildminds.liveengine.anim.core.clip;

import java.util.List;

public final class Channel {
   public static final Channel EMPTY = new Channel(List.of());
   private final Keyframe[] frames;
   private final double[] ends;

   public Channel(List<Keyframe> keyframes) {
      this.frames = keyframes.toArray(new Keyframe[0]);
      this.ends = new double[this.frames.length];
      double total = 0.0;

      for (int i = 0; i < this.frames.length; i++) {
         total += this.frames[i].length();
         this.ends[i] = total;
      }
   }

   public boolean isEmpty() {
      return this.frames.length == 0;
   }

   public int size() {
      return this.frames.length;
   }

   public Keyframe frame(int index) {
      return this.frames[index];
   }

   public double startTime(int index) {
      return index == 0 ? 0.0 : this.ends[index - 1];
   }

   public double totalLength() {
      return this.frames.length == 0 ? 0.0 : this.ends[this.frames.length - 1];
   }

   public int locate(double tick) {
      int lo = 0;
      int hi = this.ends.length - 1;
      int result = hi;

      while (lo <= hi) {
         int mid = lo + hi >>> 1;
         if (this.ends[mid] > tick) {
            result = mid;
            hi = mid - 1;
         } else {
            lo = mid + 1;
         }
      }

      return result;
   }

   public double value(double tick, Easing override) {
      int i = this.locate(tick);
      if (i < 0) {
         return Easing.lerp(null, 0.0, 0.0, 0.0, 0.0, override);
      } else {
         Keyframe frame = this.frames[i];
         return Easing.lerp(frame, tick - this.startTime(i), frame.length(), frame.start().get(), frame.end().get(), override);
      }
   }
}

package com.wildminds.liveengine.anim.core.clip;

public record Clip(String name, double length, Clip.Loop loop, Track[] tracks, Clip.Sound[] sounds) {
   public Track track(String bone) {
      for (Track t : this.tracks) {
         if (t.bone().equals(bone)) {
            return t;
         }
      }

      return null;
   }

   public static enum Loop {
      PLAY_ONCE,
      LOOP,
      HOLD_ON_LAST_FRAME;
   }

   public record Sound(double tick, String effect) {
   }
}

package com.wildminds.liveengine.chassis.component.interaction;

public enum HoldMark {
   NONE,
   HAND,
   PET;

   public static HoldMark of(boolean courting, int rung, boolean touched, boolean asksTouch, boolean handStage, boolean groomHated, boolean inPlay) {
      if (!courting || rung != 1 || !handStage || groomHated) {
         return NONE;
      } else if (!touched) {
         return asksTouch ? HAND : NONE;
      } else {
         return inPlay ? NONE : PET;
      }
   }
}

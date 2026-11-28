package com.wildminds.liveengine.fauna.api;

public enum Order {
   STAY,
   FOLLOW,
   FREE;

   public static Order of(com.wildminds.liveengine.chassis.component.command.Stance stance) {
      return values()[stance.ordinal()];
   }
}

package com.wildminds.liveengine.fauna.behavior;

public interface Laddered {
   String rungName();

   default boolean quietRung() {
      return false;
   }
}

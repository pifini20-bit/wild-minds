package com.wildminds.liveengine.fauna.behavior;

import com.wildminds.liveengine.fauna.api.AnimalHandle;

public interface Behavior {
   default void start(AnimalHandle handle, MoveVerbs move, long now) {
   }

   void tick(AnimalHandle var1, MoveVerbs var2, long var3);

   default void stop(AnimalHandle handle, MoveVerbs move, long now) {
   }
}

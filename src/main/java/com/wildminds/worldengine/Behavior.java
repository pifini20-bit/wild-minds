package com.wildminds.worldengine;

/**
 * What the world does while a drive holds it: the event (the Live Engine's Behavior, for a world). Begun when the drive
 * takes hold (and if it cannot happen here and now, it says so, and the drive lets go at once, its store unspent);
 * ticked each tick; it says when it has run its course, and the drive lets go; ended then. Wild Minds gives one for each
 * event ({@code com.wildminds.world.WorldEvents}).
 */
public interface Behavior {
   /** Begun: false if it cannot happen here and now. */
   default boolean start(WorldMind mind, Drive drive) {
      return true;
   }

   void tick(WorldMind mind, Drive drive);

   /** Whether it has run its course. */
   boolean over(WorldMind mind, Drive drive);

   default void stop(WorldMind mind, Drive drive) {
   }
}

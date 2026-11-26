package com.wildminds.fauna;

/**
 * What a creature does while a drive holds it (Dragons Library's fauna.behavior.Behavior): begun when the drive takes
 * hold, ticked each tick, ended when another takes over. Each kind of creature gives its own for each drive.
 */
public interface Behavior<B> {
   default void start(B body, FaunaMind mind) {
   }

   void tick(B body, FaunaMind mind);

   default void stop(B body, FaunaMind mind) {
   }
}

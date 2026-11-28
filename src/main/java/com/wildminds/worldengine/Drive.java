package com.wildminds.worldengine;

import org.jspecify.annotations.Nullable;

/**
 * One event a world may want to happen (the Live Engine's Drive, for a world): it bids from 0 to 1 each think, and the
 * arbiter gives the world to the strongest. Unlike a creature's, a world's drive spends its store as its event begins
 * ({@link #spends()} of it), and rests a while once its event is over ({@link #rests()}). One that needs a subject (a
 * player it is about) elects one as it bids, and drops out when it has none.
 */
public interface Drive {
   String id();

   float score(WorldMind mind);

   /** The reservoir it spends, if any. */
   default @Nullable String store() {
      return null;
   }

   /** How much of its store its event spends as it begins (0 to 1). */
   default float spends() {
      return 0.9F;
   }

   default boolean needsASubject() {
      return false;
   }

   /** The player its event is about (elected as it bids), if it needs one. */
   default @Nullable Representation subject() {
      return null;
   }

   /** Its event is to be about {@code who} (an event begun by command). */
   default void choose(@Nullable Representation who) {
   }

   /** Rises to its bid at once, rather than over a few thinks. */
   default boolean instant() {
      return false;
   }

   /** How fast its bid settles once the cause is gone (1 ordinary). */
   default float settles(WorldMind mind) {
      return 1.0F;
   }

   /** How long it rests once its event is over (ticks): it bids nothing till then. */
   default long rests() {
      return 2400L;
   }

   /**
    * Whether a rival may take over from it before it is over, as a creature's drives are taken over (by beating it by
    * 30%): only the world's quiet does; an event, once begun, runs its course.
    */
   default boolean yields() {
      return false;
   }
}

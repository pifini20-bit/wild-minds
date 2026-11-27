package com.wildminds.fauna;

/**
 * One thing a creature may want to do (Dragons Library's fauna.drive.Drive): it bids from 0 to 1 each think, and the
 * arbiter gives the creature to the strongest. A drive with a store (a reservoir it spends) lets go once that has been
 * spent down far enough; one that needs a subject drops out at once when it has none.
 */
public interface Drive {
   String id();

   float score(FaunaMind mind);

   /** The reservoir it spends, if any. */
   default String store() {
      return null;
   }

   default boolean needsASubject() {
      return false;
   }

   /** Rises to its bid at once (an emergency), rather than over a few thinks. */
   default boolean instant() {
      return false;
   }

   /** How fast its bid settles once the cause is gone (1 ordinary). */
   default float settles(FaunaMind mind) {
      return 1.0F;
   }
}

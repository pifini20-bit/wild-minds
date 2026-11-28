package com.wildminds.liveengine.fauna.api;

import java.util.UUID;
import javax.annotation.Nullable;

public interface Gullet {
   boolean eatItem(UUID var1);

   default boolean chewing() {
      return false;
   }

   default boolean snatch(UUID holder) {
      return false;
   }

   @Nullable
   default UUID loot() {
      return null;
   }

   default boolean eatLoot() {
      return false;
   }

   default void dropLoot() {
   }

   default boolean present(UUID itemId) {
      return true;
   }

   default boolean takeItem(UUID itemId) {
      return false;
   }

   default void stash() {
   }
}

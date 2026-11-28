package com.wildminds.liveengine.genetics.client;

import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Predicate;

final class CacheEviction {
   private CacheEviction() {
   }

   static <K, V> boolean evictOldestFree(Map<K, V> cache, Predicate<V> pinned, Consumer<V> close) {
      Iterator<Entry<K, V>> it = cache.entrySet().iterator();

      while (it.hasNext()) {
         V value = it.next().getValue();
         if (!pinned.test(value)) {
            close.accept(value);
            it.remove();
            return true;
         }
      }

      return false;
   }
}

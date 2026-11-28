package com.wildminds.liveengine.fauna.debug;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import org.slf4j.Logger;
import com.wildminds.liveengine.platform.Logs;

public final class MindLog {
   private static final Logger LOG = Logs.get("MINDLOG");
   private static final Map<UUID, Map<UUID, String>> LAST = new HashMap<>();

   private MindLog() {
   }

   public static boolean on() {
      return TameLog.on();
   }

   public static void holder(String species, UUID animal, String from, String to, String bids, @Nullable UUID subject, long gameTime) {
      if (on()) {
         LOG.info("{} {} t={} DRIVE {} -> {} subject={} bids {}", new Object[]{species, animal, gameTime, from, to, subject, bids});
      }
   }

   public static void standing(String species, UUID animal, UUID other, String state, String numbers, long gameTime) {
      if (on()) {
         Map<UUID, String> last = LAST.computeIfAbsent(animal, id -> new HashMap<>());
         if (!state.equals(last.put(other, state))) {
            LOG.info("{} {} {} t={} STATE {} | {}", new Object[]{species, animal, other, gameTime, state, numbers});
         }
      }
   }

   public static void event(String species, UUID animal, @Nullable UUID other, String what, long gameTime) {
      if (on()) {
         LOG.info("{} {} {} t={} {}", new Object[]{species, animal, other, gameTime, what});
      }
   }
}

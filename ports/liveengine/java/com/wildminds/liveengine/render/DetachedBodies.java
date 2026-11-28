package com.wildminds.liveengine.render;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.util.Util;
import com.wildminds.liveengine.chassis.FaunaBase;

public final class DetachedBodies {
   private static final long KEEP_MILLIS = 1000L;
   private static final Map<Integer, DetachedBodies.Seen> SEEN = new HashMap<>();

   private DetachedBodies() {
   }

   static void drawn(FaunaBase body) {
      if (body.level().getEntity(body.getId()) != body) {
         SEEN.computeIfAbsent(body.getId(), id -> new DetachedBodies.Seen(body)).at = Util.getMillis();
      }
   }

   public static void sweep() {
      if (!SEEN.isEmpty()) {
         long now = Util.getMillis();
         Iterator<DetachedBodies.Seen> it = SEEN.values().iterator();

         while (it.hasNext()) {
            DetachedBodies.Seen seen = it.next();
            if (now - seen.at > 1000L) {
               it.remove();
               FaunaRenderer.onBodyRemoved(seen.body);
            }
         }
      }
   }

   private static final class Seen {
      final FaunaBase body;
      long at;

      Seen(FaunaBase body) {
         this.body = body;
      }
   }
}

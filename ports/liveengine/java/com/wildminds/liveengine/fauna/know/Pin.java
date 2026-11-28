package com.wildminds.liveengine.fauna.know;

import java.util.UUID;
import javax.annotation.Nullable;

final class Pin {
   @Nullable
   private UUID subject;
   private float level;
   private long until;

   void hold(UUID subject, float level, long until) {
      this.subject = subject;
      this.level = level;
      this.until = until;
   }

   @Nullable
   UUID subject(long now) {
      if (this.subject != null && now >= this.until) {
         this.subject = null;
      }

      return this.subject;
   }

   float level(UUID id, long now) {
      return id.equals(this.subject(now)) ? this.level : 0.0F;
   }
}

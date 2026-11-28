package com.wildminds.liveengine.fauna.core;

import java.util.UUID;
import javax.annotation.Nullable;
import com.wildminds.liveengine.fauna.api.ExpressionKey;
import com.wildminds.liveengine.fauna.behavior.Behavior;
import com.wildminds.liveengine.fauna.behavior.Contest;
import com.wildminds.liveengine.fauna.behavior.Shoo;
import com.wildminds.liveengine.fauna.drive.WarnDrive;
import com.wildminds.liveengine.fauna.know.Representation;

final class Warnings {
   private static final String WARN = ExpressionKey.drive("warn", ExpressionKey.Edge.BEGIN).key();
   private static final String DISPLAY = ExpressionKey.rung("rival", Contest.Rung.DISPLAY.name(), ExpressionKey.Edge.ENTER).key();
   private static final String SHOO = ExpressionKey.rung("space", Shoo.Rung.WARN.name(), ExpressionKey.Edge.ENTER).key();

   private Warnings() {
   }

   @Nullable
   static UUID subjectOf(FaunaMind mind, ExpressionKey key) {
      String word = key.key();
      if (word.equals(WARN)) {
         Representation subject = WarnDrive.subject(mind.context());
         return subject == null ? null : subject.id();
      } else {
         Behavior running = mind.runningBehavior();
         if (word.equals(DISPLAY) && running instanceof Contest contest) {
            return contest.rival();
         } else {
            return word.equals(SHOO) && running instanceof Shoo shoo ? shoo.crowder() : null;
         }
      }
   }
}

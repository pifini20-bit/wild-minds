package com.wildminds.liveengine.body.anim.binding;

import java.util.Locale;

public enum PlayBehavior {
   LOOP,
   PLAY_ONCE,
   HOLD_ON_LAST_FRAME;

   public static PlayBehavior parse(String s, PlayBehavior defaultVal) {
      if (s == null) {
         return defaultVal;
      } else {
         String var2 = s.toUpperCase(Locale.ROOT);

         return switch (var2) {
            case "PLAY_ONCE" -> PLAY_ONCE;
            case "HOLD_ON_LAST_FRAME" -> HOLD_ON_LAST_FRAME;
            default -> LOOP;
         };
      }
   }
}

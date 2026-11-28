package com.wildminds.liveengine.fauna.know;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.core.MindValue;

public final class MemorySheet {
   private static final MindValue RECENT_ROWS = MindValue.of("memory.recent_rows", 32.0);
   private static final MindValue KEPT_ROWS = MindValue.of("memory.kept_rows", 100.0);
   private static final MindValue AWAY_DAYS = MindValue.of("memory.away_days", 2.0);
   private static final MindValue KEPT_LINE = MindValue.of("memory.kept_line", 0.2);

   private MemorySheet() {
   }

   public static int recentRows() {
      return Math.max(1, RECENT_ROWS.i());
   }

   public static int keptRows() {
      return Math.max(0, KEPT_ROWS.i());
   }

   public static long awayTicks() {
      return Math.max(1, AWAY_DAYS.i()) * 24000L;
   }

   public static float keptLine() {
      return Mth.clamp(KEPT_LINE.f(), 0.0F, 1.0F);
   }

   public static String line() {
      return "recent " + recentRows() + " | kept " + keptRows() + " | away " + Math.max(1, AWAY_DAYS.i()) + "d | line " + keptLine();
   }
}

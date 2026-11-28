package com.wildminds.liveengine.fauna.reservoir;

import com.wildminds.liveengine.fauna.core.MindValue;

public final class ReservoirTuning {
   public static final float REFRESHES_PER_DAY = 1200.0F;
   public static final float SLEEP_DEBT_PER_REFRESH = 8.3333335E-4F;
   public static final MindValue SLEEP_FILL_TICKS = MindValue.line("reservoir.sleep_fill_ticks", "energy", 6000.0, 3000.0);
   public static final MindValue SLEEP_RESTORE_PER_REFRESH = MindValue.derived(() -> 20.0F / Math.max(1.0F, SLEEP_FILL_TICKS.f()));
   public static final MindValue EXERTION = MindValue.of("fatigue.exertion", 2.0);
   public static final MindValue SPENT_REGEN = MindValue.of("fatigue.spent_regen", 0.3);
   public static final float COMPANY_PER_REFRESH = 0.0033333334F;
   public static final float COMPANY_DRAIN_PER_REFRESH = 0.016666668F;

   private ReservoirTuning() {
   }
}

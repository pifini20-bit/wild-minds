package com.wildminds.liveengine.fauna.know;

import com.wildminds.liveengine.fauna.core.MindValue;

public final class LarderTuning {
   public static final long SNUB_TICKS = 6000L;
   public static final int SNUB_CAP = 8;
   public static final MindValue LOOM_HEED = MindValue.line("larder.loom_heed", "guardedness", 0.45F, 0.9F);
   public static final MindValue LOOM_PRESENCE = MindValue.of("larder.loom_presence", 0.85F);

   private LarderTuning() {
   }
}

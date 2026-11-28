package com.wildminds.liveengine.fauna.know;

import com.wildminds.liveengine.fauna.core.MindValue;

public final class BendTuning {
   public static final MindValue TOLERANCE_SPAN = MindValue.of("bend.tolerance_span", 0.5);
   public static final MindValue TOLERANCE_PACK_MAX = MindValue.of("bend.tolerance_pack_max", 0.8F);
   public static final MindValue BEFRIEND_SLACK = MindValue.of("bend.befriend_slack", 0.1F);
   public static final MindValue AGGRESSION_SLOWS_WARMTH = MindValue.of("acts.household.aggression_slows", 0.5);
   public static final MindValue FIGHT_LINE = MindValue.of("bend.fight_line", 0.5);
   public static final MindValue FIGHT_BAND = MindValue.of("bend.fight_band", 0.1F);
   public static final MindValue CORNERED_RELIEF = MindValue.of("bend.cornered_relief", 0.2F);
   public static final MindValue CORNERED_LINE = MindValue.derived(() -> FIGHT_LINE.f() * (1.0F - CORNERED_RELIEF.f()));
   public static final MindValue PACK_LINE_FLOOR = MindValue.derived(() -> SocialBookTuning.PERMANENT_BAND.f() * 0.4F);
   public static final MindValue REMEMBERED_INDIVIDUALS = MindValue.of("bend.remembered_individuals", 16.0);
   public static final MindValue DEFEND_FLOOR = MindValue.of("bend.defend_floor", 0.4F);

   private BendTuning() {
   }
}

package com.wildminds.liveengine.fauna.know;

import com.wildminds.liveengine.fauna.core.MindValue;

public final class CrowdingTuning {
   public static final MindValue SPACE_BODIES = MindValue.line("crowding.space_bodies", "guardedness", 3.0, 8.0);
   public static final MindValue HUDDLE_BODIES = MindValue.line("crowding.huddle_bodies", "guardedness", 0.25, 1.75);
   public static final MindValue GUARD_SYMPATHY_SHARE = MindValue.of("crowding.guard_sympathy_share", 0.6F);
   public static final MindValue SOLICIT_SPACE_FRACTION = MindValue.of("crowding.solicit_space_fraction", 0.8F);
   public static final double VANILLA_INTERACTION_REACH = 4.5;
   public static final double HAND_REACH = 4.0;
   public static final MindValue SOLICIT_SIGHT_SHARE = MindValue.of("crowding.solicit_sight_share", 0.3);
   public static final double SOLICIT_ARRIVAL_SLACK = 0.25;

   private CrowdingTuning() {
   }
}

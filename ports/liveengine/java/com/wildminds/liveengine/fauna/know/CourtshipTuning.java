package com.wildminds.liveengine.fauna.know;

import com.wildminds.liveengine.fauna.core.MindValue;

public final class CourtshipTuning {
   public static final MindValue FAMILIAR_LINE = MindValue.line("taming.familiar_line", "comfort", 0.25, 1.1F);
   public static final MindValue FAMILIAR_LINE_MIN = MindValue.of("taming.familiar_line_min", 0.3F);
   public static final MindValue FAMILIAR_LINE_MAX = MindValue.of("taming.familiar_line_max", 0.95F);
   public static final float COMFORT_AXES = 3.0F;
   public static final MindValue FEED_LIKE = MindValue.of("acts.feed.like", 0.05F);
   public static final MindValue LIKE_FAMILIARITY = MindValue.of("acts.liked.familiarity", 0.6F);
   public static final MindValue TOUCH_FAMILIARITY = MindValue.of("acts.touch.familiarity", 0.2F);
   public static final MindValue TAG_FAMILIARITY = MindValue.of("acts.tag.familiarity", 0.25);
   public static final MindValue SPAR_FAMILIARITY = MindValue.of("acts.spar.familiarity", 0.3F);
   public static final MindValue HUNT_TOGETHER_LIKE = MindValue.of("acts.hunt_together.like", 0.15F);
   public static final MindValue GIFT_LIKE = MindValue.of("acts.gift.like", 0.16F);
   public static final MindValue COMPANY_TICKS = MindValue.of("taming.company_ticks", 1200.0);
   public static final double REST_RING = 8.0;
   public static final MindValue CAREFUL_TICKS = MindValue.of("taming.careful_ticks", 100.0);
   public static final MindValue DEFEND_LIKE = MindValue.of("acts.defend.like", 0.15F);
   public static final MindValue RIDE_PAY = MindValue.of("acts.ride.like", 0.018F);
   public static final MindValue COMPANY_PAY = MindValue.of("acts.company.like", 0.006F);
   public static final MindValue FREED_LIKE = MindValue.of("acts.freed.like", 0.05F);
   public static final double COMPANY_RING = 16.0;
   public static final MindValue BOND_PER_PAY = MindValue.of("taming.bond_per_pay", 105.0);
   public static final MindValue KEEP_HALF_LIFE_TICKS = MindValue.of("taming.keep_half_life_ticks", 6000.0);
   public static final MindValue HEED_LIKE = MindValue.of("acts.heed.like", 0.12F);
   public static final MindValue PUSH_LIKE = MindValue.of("acts.push.like", 0.1F);
   public static final MindValue COMPANY_MINUTES = MindValue.line("taming.company_minutes", "comfort", 15.0, 30.0);
   public static final MindValue COMPANY_FOLLOW = MindValue.of("taming.company_follow", 2.0);
   public static final MindValue KNOWING_PACE = MindValue.of("acts.knowing.pace", 0.35F);
   public static final float MINUTE_TICKS = 1200.0F;
   public static final int MINUTE_TICKS_INT = 1200;
   public static final MindValue WARM_PER_FAMILIARITY = MindValue.of("acts.company.warm_per_familiarity", 0.25);
   public static final MindValue WEIGHT = MindValue.line("taming.weight", "receptivity", 0.4F, 1.5);
   public static final MindValue CALM_MANNER = MindValue.derived(() -> MannerTuning.PRESENT.f() * 3.0F);
   public static final MindValue ASK_LINE = MindValue.of("taming.ask_line", 0.5);
   public static final MindValue UNASKED_SHARE = MindValue.of("taming.unasked_share", 0.5);
   public static final MindValue MEAL_FAVOURITE = MindValue.of("taming.meal_favourite", 1.5);
   public static final MindValue MEAL_TREAT = MindValue.of("taming.meal_treat", 2.0);
   public static final MindValue HAD_PAY_RETAIN = MindValue.of("taming.had_pay_retain", 0.65F);
   public static final MindValue SITTING_WORTH = MindValue.of("taming.sitting_worth", 0.12F);
   public static final MindValue BLOW_LIKE = MindValue.of("acts.blow.like", 0.03F);
   public static final MindValue SATED_HAD = MindValue.of("taming.sated_had", 0.8F);
   public static final MindValue SATED_CLEAR = MindValue.of("taming.sated_clear", 0.35F);
   public static final float SATED_COUNT = 3.74F;
   public static final MindValue HEED_FLOOR = MindValue.of("taming.heed_floor", 0.3F);
   public static final MindValue FEAR_DAMP = MindValue.of("taming.fear_damp", 0.5);
   public static final MindValue HAD_ASK_RETAIN = MindValue.of("taming.had_ask_retain", 0.35F);
   public static final MindValue HAD_HALF_LIFE_TICKS = MindValue.of("taming.had_half_life_ticks", 1200.0);
   public static final MindValue HUNGER_SHARE = MindValue.of("taming.hunger_share", 0.9F);
   public static final MindValue PLAY_ASK = MindValue.of("taming.play_ask", 0.8F);
   public static final MindValue FEAR_MELT = MindValue.of("acts.kindness.fear_melt", 1.25);
   public static final MindValue TOUCHES_TO_INSIST = MindValue.of("taming.touches_to_insist", 3.0);
   public static final MindValue TOUCH_PRESS = MindValue.derived(() -> 1.0F / TOUCHES_TO_INSIST.i());
   public static final int VANILLA_USE_DELAY_TICKS = 4;
   public static final int TOUCH_GRACE_TICKS = 12;
   public static final int MOUNT_AFTER_RUNG_TICKS = 20;
   public static final MindValue TAG_CATCHES_MIN = MindValue.of("taming.tag_catches_min", 2.0);
   public static final MindValue TAG_CATCHES_SPREAD = MindValue.of("taming.tag_catches_spread", 2.0);
   public static final float TAG_AXES = 2.0F;
   public static final MindValue SPAR_HITS_MIN = MindValue.of("taming.spar_hits_min", 3.0);
   public static final MindValue SPAR_HITS_SPREAD = MindValue.of("taming.spar_hits_spread", 3.0);
   public static final MindValue BUCKS_MIN = MindValue.of("taming.bucks_min", 1.0);
   public static final MindValue BUCKS_SPREAD = MindValue.of("taming.bucks_spread", 2.0);
   public static final float RODEO_AXES = 2.0F;
   public static final MindValue DESIRE_FLOOR = MindValue.of("taming.desire_floor", 0.1F);
   public static final MindValue IDLE_WANT = MindValue.of("taming.idle_want", 0.3F);
   public static final MindValue ASK_PATIENCE_TICKS = MindValue.of("taming.ask_patience_ticks", 1200.0);
   public static final double ASK_TELL_RANGE = 32.0;

   private CourtshipTuning() {
   }
}

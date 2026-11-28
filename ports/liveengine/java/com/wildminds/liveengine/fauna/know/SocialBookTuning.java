package com.wildminds.liveengine.fauna.know;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.core.MindValue;

public final class SocialBookTuning {
   public static final MindValue CALM_STEP = MindValue.of("acts.calm.step", 0.02);
   public static final MindValue CALM_PAST_ZERO = MindValue.of("acts.calm.past_zero", 0.25);
   public static final MindValue CALM_LIKE_BOOST = MindValue.of("acts.calm.like_boost", 4.0);
   public static final MindValue WARM_PATIENCE = MindValue.of("acts.warmth.patience", 0.5);
   public static final MindValue STICKINESS = MindValue.of("social.stickiness", 0.9F);
   public static final MindValue FAMILIARITY_PER_NOTE = MindValue.of("acts.note.familiarity", 0.05F);
   public static final MindValue DEFEAT_LIKE_SHARE = MindValue.of("acts.defeat.like_share", 0.5);
   public static final MindValue KINDNESS_LIKE = MindValue.of("acts.kindness.like", 0.08F);
   public static final MindValue KINDNESS_FEAR_SHARE = MindValue.of("acts.kindness.fear_share", 0.5);
   public static final MindValue FORGIVE_LIKE_PER_TICK = MindValue.derived(() -> KINDNESS_LIKE.f() / 2.0F / 1200.0F);
   public static final MindValue FEED_FLOOR_SHARE = MindValue.of("acts.feed.floor_share", 0.25);
   public static final long DAY_TICKS = 24000L;
   public static final MindValue HABITUATE_PERIOD_TICKS = MindValue.derived(() -> (long)(24000.0F * FAMILIARITY_PER_NOTE.f()));
   public static final MindValue DAY_RETENTION = MindValue.of("memory.feeling_kept_per_day", 0.85F);
   public static final MindValue PERMANENT_BAND = MindValue.of("social.permanent_band", 0.5);
   public static final MindValue FORGET_BELOW = MindValue.derived(() -> PERMANENT_BAND.f() * 0.5F);
   public static final MindValue KEEP_FAMILIAR = MindValue.derived(() -> FAMILIARITY_PER_NOTE.f() * 2.0F);
   public static final MindValue KIND_ACQUAINTANCES = MindValue.of("social.kind_acquaintances", 3.0);
   public static final MindValue PLAYED_LIKE_SHARE = MindValue.of("acts.romp.like_share", 0.5);
   public static final MindValue GRIEVOUS_DAMAGE = MindValue.of("social.grievous_damage", 8.0);
   public static final MindValue GRIEVOUS_COST = MindValue.derived(() -> (1.0F - PERMANENT_BAND.f()) / 2.0F);
   public static final MindValue HOUSEHOLD_PERIODS_TO_FRIEND = MindValue.of("acts.household.periods_to_friend", 10.0);
   public static final MindValue WILD_KIN_PERIOD_MULTIPLE = MindValue.of("acts.household.wild_kin_slower", 2.0);
   public static final MindValue SETTLED_LIKE = MindValue.derived(() -> KINDNESS_LIKE.f() / 3.0F);
   public static final int BOND_LEVELS = 10;
   public static final MindValue SIDE_LEVEL = MindValue.of("social.side_level", 6.0);
   public static final MindValue GUARD_LEVEL = MindValue.of("social.guard_level", 6.0);
   public static final MindValue LOCK_LEVEL = MindValue.of("social.lock_level", 6.0);
   public static final MindValue WALK_WARMTH = MindValue.of("acts.household.walk_warmth", 3.0);
   public static final float BOND_PER_LEVEL = 100.0F;
   public static final float BOND_MAX = 1000.0F;
   public static final MindValue GRUDGE_PAY = MindValue.of("acts.kindness.grudge_pay", 0.25);
   public static final MindValue DISLIKE_DAY_RETENTION = MindValue.of("memory.dislike_kept_per_day", 0.95F);
   public static final MindValue HOUSEHOLD_LIKE_PER_PERIOD = MindValue.derived(() -> PERMANENT_BAND.f() / HOUSEHOLD_PERIODS_TO_FRIEND.f());
   public static final MindValue PLAY_LIKE_PER_PERIOD = MindValue.derived(() -> HOUSEHOLD_LIKE_PER_PERIOD.f() * 2.0F);

   private SocialBookTuning() {
   }

   public static float betrayalCost(float amount, float maxHealth) {
      if (maxHealth <= 0.0F) {
         return 1.0F;
      } else {
         float wound = Mth.clamp(amount / maxHealth, 0.0F, 1.0F);
         float woundTerm = wound * Math.min(1.0F, wound / 0.25F);
         float grade = Math.min(1.0F, Math.max(0.0F, amount) / GRIEVOUS_DAMAGE.f());
         float weaponTerm = grade * grade * GRIEVOUS_COST.f();
         return Math.max(woundTerm, weaponTerm);
      }
   }

   public static int bondLevel(float bond) {
      return Math.min(10, 1 + (int)(bond / 100.0F));
   }
}

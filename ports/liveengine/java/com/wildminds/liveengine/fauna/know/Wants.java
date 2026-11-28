package com.wildminds.liveengine.fauna.know;

import java.util.UUID;
import javax.annotation.Nullable;

public record Wants(
   float company,
   float content,
   Wants.Want want,
   @Nullable UUID warnedAt,
   float tired,
   @Nullable UUID hunting,
   float playWant,
   boolean rough,
   @Nullable UUID begging,
   boolean laden,
   @Nullable UUID approaching,
   @Nullable UUID sniffing,
   @Nullable UUID fighting
) {
   public static final Wants EAGER = new Wants(1.0F, 1.0F, Wants.Want.NONE, null);

   public Wants(
      float company,
      float content,
      Wants.Want want,
      @Nullable UUID warnedAt,
      float tired,
      @Nullable UUID hunting,
      float playWant,
      boolean rough,
      @Nullable UUID begging,
      boolean laden,
      @Nullable UUID approaching,
      @Nullable UUID sniffing
   ) {
      this(company, content, want, warnedAt, tired, hunting, playWant, rough, begging, laden, approaching, sniffing, null);
   }

   public Wants(
      float company,
      float content,
      Wants.Want want,
      @Nullable UUID warnedAt,
      float tired,
      @Nullable UUID hunting,
      float playWant,
      boolean rough,
      @Nullable UUID begging,
      boolean laden
   ) {
      this(company, content, want, warnedAt, tired, hunting, playWant, rough, begging, laden, null, null);
   }

   public Wants(float company, float content, Wants.Want want, @Nullable UUID warnedAt, float tired, @Nullable UUID hunting, float playWant, boolean rough) {
      this(company, content, want, warnedAt, tired, hunting, playWant, rough, null, false);
   }

   public Wants(float company, float content, Wants.Want want, @Nullable UUID warnedAt, float tired, @Nullable UUID hunting) {
      this(company, content, want, warnedAt, tired, hunting, 0.0F, false);
   }

   public Wants(float company, float content, Wants.Want want, @Nullable UUID warnedAt) {
      this(company, content, want, warnedAt, 0.0F, null);
   }

   public static enum Want {
      NONE,
      HUNGRY,
      LONELY,
      PLAYFUL,
      RESTLESS,
      TIRED,
      THREATENED,
      CURIOUS;
   }
}

package com.wildminds.liveengine.fauna.api;

import javax.annotation.Nullable;

public record Relation(RelationType type, float intensity, @Nullable RelationType sated) {
   public static final Relation NONE = new Relation(RelationType.IGNORES, 0.0F);

   public Relation(RelationType type, float intensity) {
      this(type, intensity, null);
   }

   public Relation plain() {
      return this.sated == null ? this : new Relation(this.type, this.intensity);
   }

   @Nullable
   public Relation whenSated() {
      return this.sated == null ? null : new Relation(this.sated, this.intensity);
   }

   public boolean matters() {
      return this.type != RelationType.IGNORES && this.intensity > 0.0F;
   }
}

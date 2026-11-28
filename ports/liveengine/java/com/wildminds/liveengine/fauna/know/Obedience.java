package com.wildminds.liveengine.fauna.know;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.Order;

public final class Obedience {
   private float value;
   private boolean settled;
   private float forced = Float.NaN;
   private long lastSensed = Long.MIN_VALUE;
   private float ceiling;
   private float away = 1.0F;
   private float ownerFind;
   private float worstAlarm;
   private float ownerDanger;
   private final float[] demand = new float[Order.values().length];
   private boolean estranged;
   @Nullable
   private Vec3 post;
   private static final String TAG_SEEN = "ComplySeen";
   private static final String TAG_POST = "ComplyPost";

   public void integrate(
      long now,
      float bond,
      float steadiness,
      float sympathy,
      float bravery,
      float ownerFind,
      float worstAlarm,
      float ownerDanger,
      float temper,
      boolean estranged,
      float estrangement
   ) {
      this.ownerFind = ownerFind;
      this.worstAlarm = worstAlarm;
      this.ownerDanger = ownerDanger;
      this.estranged = estranged;
      if (ownerFind > 0.0F || this.lastSensed == Long.MIN_VALUE) {
         this.lastSensed = now;
      }

      this.ceiling = Compliance.ceiling(bond, steadiness, sympathy, estranged ? estrangement : 0.0F);
      this.away = Compliance.away(now - this.lastSensed, SocialBookTuning.bondLevel(bond));
      this.value = Float.isNaN(this.forced) ? Mth.clamp(this.ceiling * temper * this.away, 0.0F, 1.0F) : this.forced;
      this.settled = true;

      for (Order order : Order.values()) {
         this.demand[order.ordinal()] = Demand.of(order, worstAlarm, ownerDanger, bravery);
      }
   }

   public boolean obeys(Order order) {
      return !this.settled || Demand.obeys(this.listens(), this.demand[order.ordinal()]);
   }

   public float demand(Order order) {
      return this.demand[order.ordinal()];
   }

   public boolean estranged() {
      return this.estranged;
   }

   public float cap() {
      return this.ceiling;
   }

   public float compliance() {
      return this.value;
   }

   public float equilibrium() {
      return this.ceiling;
   }

   public float ownerFind() {
      return this.ownerFind;
   }

   public float away() {
      return this.away;
   }

   public float worstAlarm() {
      return this.worstAlarm;
   }

   public float ownerDanger() {
      return this.ownerDanger;
   }

   public float share() {
      return this.settled ? this.value : 0.0F;
   }

   public float listens() {
      return Math.max(this.share(), ObedienceTuning.BASELINE.f());
   }

   public void ordered(Vec3 at) {
      this.post = at;
   }

   @Nullable
   public Vec3 post() {
      return this.post;
   }

   public boolean settled() {
      return this.settled;
   }

   public float force(float level) {
      this.forced = Mth.clamp(level, 0.0F, 1.0F);
      this.value = this.forced;
      this.settled = true;
      return this.forced;
   }

   public void save(CompoundTag tag) {
      if (this.lastSensed != Long.MIN_VALUE) {
         tag.putLong("ComplySeen", this.lastSensed);
      }

      if (this.post != null) {
         tag.putDouble("ComplyPostX", this.post.x);
         tag.putDouble("ComplyPostY", this.post.y);
         tag.putDouble("ComplyPostZ", this.post.z);
      }
   }

   public void load(CompoundTag tag) {
      if (tag.contains("ComplyPostX")) {
         this.post = new Vec3(tag.getDoubleOr("ComplyPostX", 0.0D), tag.getDoubleOr("ComplyPostY", 0.0D), tag.getDoubleOr("ComplyPostZ", 0.0D));
      }

      if (tag.contains("ComplySeen")) {
         this.lastSensed = tag.getLongOr("ComplySeen", 0L);
      }
   }
}

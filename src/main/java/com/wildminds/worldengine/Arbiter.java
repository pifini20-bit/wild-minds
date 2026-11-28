package com.wildminds.worldengine;

import java.util.List;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * What the world does next (the Live Engine's Arbiter, modified for a world). Each drive's bid is smoothed as a
 * creature's is: it rises half way to a higher bid each think (an instant drive at once) and decays slowly from a lower
 * one, so a passing cue does not set an event off; and the world's caprice makes each bid waver a little, think to
 * think. The strongest smoothed bid over the noise floor wins, but to take over from the world's quiet a rival must
 * beat it by 30% (or reach 0.95), as with a creature. What is changed: an event, once it holds, holds until it has run
 * its course (a world does not change its mind mid-event); then its drive's bid drops to nothing and it rests (its
 * {@link Drive#rests()}), and for a breather of a minute only the quiet may hold. An event that cannot happen here and
 * now lets go at once and rests half a minute.
 */
public final class Arbiter {
   static final float NOISE_FLOOR = 0.02F;
   static final float RISE = 0.5F;
   static final float DECAY = 0.005F;
   /** After an event, how long only the quiet may hold (ticks). */
   public static final long BREATHER = 1200L;
   /** How long a drive whose event could not happen rests (ticks). */
   static final long BALKED = 600L;
   private final List<Drive> drives;
   private final float[] smoothed;
   private final float[] raw;
   private final long[] restUntil;
   private @Nullable Drive holder;
   private int holderIndex = -1;
   private long lastScoreAge = Long.MIN_VALUE;
   private long breatherUntil = Long.MIN_VALUE;

   public Arbiter(List<Drive> drives) {
      this.drives = List.copyOf(drives);
      this.smoothed = new float[this.drives.size()];
      this.raw = new float[this.drives.size()];
      this.restUntil = new long[this.drives.size()];
      java.util.Arrays.fill(this.restUntil, Long.MIN_VALUE);
   }

   public @Nullable Drive holder() {
      return this.holder;
   }

   public List<Drive> drives() {
      return this.drives;
   }

   public float scoreOf(int i) {
      return this.smoothed[i];
   }

   /** Whether drive {@code i} is resting (its event lately over, or balked), or the world is taking a breather. */
   public boolean resting(int i, long now) {
      return now < this.restUntil[i] || !this.drives.get(i).yields() && now < this.breatherUntil;
   }

   public void score(WorldMind mind) {
      long age = mind.age();
      long now = mind.now();
      long elapsed = this.lastScoreAge == Long.MIN_VALUE ? 1L : Math.max(1L, age - this.lastScoreAge);
      this.lastScoreAge = age;
      float caprice = mind.trait(Trait.CAPRICE);
      for (int i = 0; i < this.drives.size(); i++) {
         Drive d = this.drives.get(i);
         if (d == this.holder && !d.yields()) {
            // (an event under way is not bid for again: it keeps whom it is about)
            continue;
         }

         float target = 0.0F;
         if (mind.permits.test(d.id()) && !this.resting(i, now)) {
            float waver = 1.0F + caprice * 0.4F * (mind.draw(7368787L * (i + 1) + age) - 0.5F);
            target = Mth.clamp(d.score(mind) * waver, 0.0F, 1.0F);
         }

         this.raw[i] = target;
         if (target > this.smoothed[i]) {
            this.smoothed[i] += (target - this.smoothed[i]) * (d.instant() ? 1.0F : RISE);
         } else {
            this.smoothed[i] = Math.max(target, this.smoothed[i] - DECAY * elapsed * d.settles(mind));
         }
      }
   }

   /** Who holds the world now; {@code over}: whether what holds it has run its course. */
   public @Nullable Drive pick(WorldMind mind, boolean over) {
      if (this.holder != null && !this.holder.yields()) {
         if (!over) {
            return this.holder;
         }

         this.finish(mind, this.holderIndex, this.holder.rests());
         this.breatherUntil = mind.now() + BREATHER;
      }

      if (this.holder != null && this.holder.needsASubject() && this.raw[this.holderIndex] <= NOISE_FLOOR) {
         this.smoothed[this.holderIndex] = 0.0F;
      }

      long now = mind.now();
      int best = -1;
      float bestScore = NOISE_FLOOR;
      for (int i = 0; i < this.drives.size(); i++) {
         float s = this.effective(i, now);
         if (s > bestScore) {
            bestScore = s;
            best = i;
         }
      }

      if (best < 0) {
         this.holder = null;
         this.holderIndex = -1;
         return null;
      }

      Drive winner = this.drives.get(best);
      if (this.holder != null && winner != this.holder) {
         if (bestScore < preemptBarrier(this.effective(this.holderIndex, now))) {
            return this.holder;
         }
      }

      this.holder = winner;
      this.holderIndex = best;
      return this.holder;
   }

   private float effective(int i, long now) {
      return i < 0 || this.resting(i, now) ? 0.0F : this.smoothed[i];
   }

   public static float preemptBarrier(float incumbent) {
      return Math.max(incumbent, Math.min(1.3F * incumbent, 0.95F));
   }

   /** What holds it could not happen here and now: it lets go, and rests a little. */
   public void balked(WorldMind mind) {
      if (this.holderIndex >= 0) {
         this.finish(mind, this.holderIndex, BALKED);
      }
   }

   /** {@code d} is to hold it now, whatever held it (an event begun by command): the caller has ended what held it. */
   public void force(Drive d) {
      int i = this.drives.indexOf(d);
      if (i < 0) {
         return;
      }

      this.smoothed[i] = 1.0F;
      this.restUntil[i] = Long.MIN_VALUE;
      this.breatherUntil = Long.MIN_VALUE;
      this.holder = d;
      this.holderIndex = i;
   }

   /** Every drive's rest, and the breather, forgotten (tests). */
   public void unrest() {
      java.util.Arrays.fill(this.restUntil, Long.MIN_VALUE);
      this.breatherUntil = Long.MIN_VALUE;
   }

   private void finish(WorldMind mind, int i, long rest) {
      this.smoothed[i] = 0.0F;
      this.restUntil[i] = mind.now() + rest;
      this.holder = null;
      this.holderIndex = -1;
   }
}

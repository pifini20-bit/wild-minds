package com.wildminds.fauna;

import java.util.List;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Who holds the creature (Dragons Library's fauna.arbiter.Arbiter, as it is). Each drive's bid is smoothed: it rises
 * half way to a higher bid each think (an instant drive at once) and decays slowly from a lower one, so a passing cue
 * does not flip the creature's mind. The strongest smoothed bid over the noise floor wins, but to take over from the
 * drive holding it a rival must beat it by 30% (or reach 0.95, an emergency). A drive that spends a store is let go
 * once the store is down to a drawn share (35 to 75%) of where it began: a creature has had enough before it is empty.
 */
public final class Arbiter {
   static final float NOISE_FLOOR = 0.02F;
   static final float RISE = 0.5F;
   static final float DECAY = 0.005F;
   private final List<Drive> drives;
   private final float[] smoothed;
   private final float[] raw;
   private @Nullable Drive holder;
   private int holderIndex = -1;
   private long lastScoreAge = Long.MIN_VALUE;
   private float entryLevel;
   private float releaseLevel = -1.0F;
   private boolean released;

   public Arbiter(List<Drive> drives) {
      this.drives = List.copyOf(drives);
      this.smoothed = new float[this.drives.size()];
      this.raw = new float[this.drives.size()];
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

   public void score(FaunaMind mind) {
      long now = mind.age();
      long elapsed = this.lastScoreAge == Long.MIN_VALUE ? 1L : Math.max(1L, now - this.lastScoreAge);
      this.lastScoreAge = now;
      for (int i = 0; i < this.drives.size(); i++) {
         Drive d = this.drives.get(i);
         float target = mind.permits.test(d.id()) ? Mth.clamp(d.score(mind) * mind.species().weight(d.id()), 0.0F, 1.0F) : 0.0F;
         this.raw[i] = target;
         if (target > this.smoothed[i]) {
            this.smoothed[i] += (target - this.smoothed[i]) * (d.instant() ? 1.0F : RISE);
         } else {
            this.smoothed[i] = Math.max(target, this.smoothed[i] - DECAY * elapsed * d.settles(mind));
         }
      }
   }

   public @Nullable Drive pick(FaunaMind mind) {
      boolean wasReleased = this.released;
      this.released = this.hasHadEnough(mind);
      if (this.released && !wasReleased && this.holderIndex >= 0) {
         this.smoothed[this.holderIndex] = this.raw[this.holderIndex];
      }

      if (this.holder != null && this.holder.needsASubject() && this.raw[this.holderIndex] <= NOISE_FLOOR) {
         this.smoothed[this.holderIndex] = 0.0F;
      }

      int best = -1;
      float bestScore = NOISE_FLOOR;
      for (int i = 0; i < this.drives.size(); i++) {
         float s = this.effective(i);
         if (s > bestScore) {
            bestScore = s;
            best = i;
         }
      }

      if (best < 0) {
         this.release();
         return null;
      }

      Drive winner = this.drives.get(best);
      if (this.holder != null && winner != this.holder) {
         if (bestScore < preemptBarrier(this.effective(this.holderIndex))) {
            return this.holder;
         }

         this.holder = null;
         this.holderIndex = -1;
      }

      if (this.holder == null) {
         this.holder = winner;
         this.holderIndex = best;
         this.reseat(mind, best);
      }

      return this.holder;
   }

   public static float preemptBarrier(float incumbent) {
      return Math.max(incumbent, Math.min(1.3F * incumbent, 0.95F));
   }

   private float effective(int i) {
      return i < 0 || i == this.holderIndex && this.released ? 0.0F : this.smoothed[i];
   }

   private boolean hasHadEnough(FaunaMind mind) {
      if (this.holder == null || this.releaseLevel < 0.0F || this.entryLevel <= 0.001F || this.holder.store() == null) {
         return false;
      }

      return mind.reservoirs().level(this.holder.store()) <= this.releaseLevel;
   }

   private void reseat(FaunaMind mind, int i) {
      Drive d = this.drives.get(i);
      this.released = false;
      if (d.store() == null) {
         this.entryLevel = 0.0F;
         this.releaseLevel = -1.0F;
         return;
      }

      this.entryLevel = mind.reservoirs().level(d.store());
      this.releaseLevel = this.entryLevel * Mth.lerp(mind.draw(98691678L + mind.age()), 0.35F, 0.75F);
   }

   private void release() {
      this.holder = null;
      this.holderIndex = -1;
      this.released = false;
      this.releaseLevel = -1.0F;
      this.entryLevel = 0.0F;
   }
}

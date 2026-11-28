package com.wildminds.liveengine.fauna.know;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.api.Relation;
import com.wildminds.liveengine.fauna.api.RelationType;

public final class SocialBook {
   private final Map<UUID, SocialBook.Opinion> book = new HashMap<>();
   @Nullable
   private BiConsumer<UUID, String> voice;
   private final Map<UUID, String> kinds = new HashMap<>();
   private final Map<UUID, SocialBook.Memory> kept = new LinkedHashMap<>();
   private final Map<UUID, Long> seen = new HashMap<>();
   private final Map<String, SocialBook.Lean> taught = new HashMap<>();
   private final Map<UUID, Long> decided = new HashMap<>();
   private final Map<UUID, Relation> bands = new HashMap<>();
   private long lastAged = Long.MIN_VALUE;
   private long clock = Long.MIN_VALUE;
   private boolean stampsMissing;

   public void voice(@Nullable BiConsumer<UUID, String> voice) {
      this.voice = voice;
   }

   private void say(@Nullable UUID id, String what) {
      if (this.voice != null) {
         this.voice.accept(id, what);
      }
   }

   private String told(SocialBook.Opinion row) {
      return String.format("fam=%.2f like=%.2f fear=%.2f anger=%.2f bond=%.0f", row.familiarity(), row.like(), row.fear(), row.anger(), row.bond());
   }

   private String tiers() {
      return "book=" + this.book.size() + " kept=" + this.kept.size();
   }

   public void kind(UUID id, String kind) {
      if (id != null && kind != null) {
         this.kinds.put(id, kind);
      }
   }

   public SocialBook.Lean lean(String kind, @Nullable UUID except) {
      SocialBook.Lean sum = this.taught.getOrDefault(kind, SocialBook.Lean.NONE);

      for (Entry<UUID, String> entry : this.kinds.entrySet()) {
         if (entry.getValue().equals(kind) && !entry.getKey().equals(except)) {
            SocialBook.Opinion row = this.book.get(entry.getKey());
            if (row != null) {
               sum = plus(sum, part(row));
            }
         }
      }

      for (Entry<UUID, SocialBook.Memory> entryx : this.kept.entrySet()) {
         UUID id = entryx.getKey();
         if (kind.equals(entryx.getValue().kind()) && !id.equals(except) && !this.kinds.containsKey(id)) {
            sum = plus(sum, part(entryx.getValue().row()));
         }
      }

      float known = SocialBookTuning.KIND_ACQUAINTANCES.f();
      return new SocialBook.Lean(Math.min(sum.warmth() / known, 1.0F), Math.min(sum.fear() / known, 1.0F), Math.min(sum.anger() / known, 1.0F));
   }

   private static SocialBook.Lean part(SocialBook.Opinion row) {
      if (row.familiarity() <= 0.0F) {
         return SocialBook.Lean.NONE;
      } else if (row.like() >= 0.0F) {
         return new SocialBook.Lean(row.like() * row.familiarity(), 0.0F, 0.0F);
      } else {
         float dislike = -row.like() * row.familiarity();
         float fear = Math.max(0.0F, row.fear());
         float felt = fear + Math.max(0.0F, row.anger());
         float feared = felt > 0.0F ? fear / felt : 0.5F;
         return new SocialBook.Lean(0.0F, dislike * feared, dislike * (1.0F - feared));
      }
   }

   private static SocialBook.Lean plus(SocialBook.Lean a, SocialBook.Lean b) {
      return new SocialBook.Lean(a.warmth() + b.warmth(), a.fear() + b.fear(), a.anger() + b.anger());
   }

   private void drop(UUID id) {
      SocialBook.Opinion row = this.book.remove(id);
      if (row != null) {
         this.say(id, "ROW let go " + this.told(row) + " " + this.tiers());
      }

      String kind = this.kinds.remove(id);
      if (row != null && kind != null) {
         this.taught.merge(kind, part(row), SocialBook::plus);
      }

      this.bands.remove(id);
      this.decided.remove(id);
      this.seen.remove(id);
   }

   public void saw(UUID id, long now) {
      if (id != null) {
         long last = this.unseenSince(id);
         this.seen.put(id, now);
         this.thaw(id, now, last);
      }
   }

   @Nullable
   private SocialBook.Opinion row(UUID id) {
      if (this.kept.containsKey(id)) {
         long last = this.unseenSince(id);
         this.thaw(id, this.clock == Long.MIN_VALUE ? last : this.clock, last);
      }

      return this.book.get(id);
   }

   private SocialBook.Opinion working(UUID id) {
      SocialBook.Opinion row = this.row(id);
      return row == null ? SocialBook.Opinion.NONE : row;
   }

   private long unseenSince(UUID id) {
      SocialBook.Memory memory = this.kept.get(id);
      Long when = this.seen.get(id);
      if (when != null) {
         return when;
      } else {
         return memory == null ? Long.MIN_VALUE : memory.away();
      }
   }

   private void thaw(UUID id, long now, long lastSeen) {
      SocialBook.Memory memory = this.kept.remove(id);
      if (memory != null) {
         SocialBook.Opinion live = this.book.get(id);
         if (live != null && live.familiarity() >= memory.row().familiarity()) {
            this.say(id, "ROW stored copy dropped for the live row " + this.told(live) + " " + this.tiers());
         } else {
            this.book.put(id, worn(memory.row(), memory.band() != null, now - lastSeen));
            this.say(id, "ROW given back " + this.told(this.book.get(id)) + " away=" + Math.max(0L, now - lastSeen) + " " + this.tiers());
            if (memory.kind() != null) {
               this.kinds.put(id, memory.kind());
            }

            if (memory.band() != null) {
               this.bands.put(id, memory.band());
            }
         }
      }
   }

   private static SocialBook.Opinion worn(SocialBook.Opinion row, boolean banded, long ticks) {
      long away = Math.max(0L, ticks);
      double days = away / 24000.0;
      float keep = (float)Math.pow(SocialBookTuning.DAY_RETENTION.f(), days);
      float like = row.like();
      if (like < 0.0F && !banded) {
         like *= (float)Math.pow(SocialBookTuning.DISLIKE_DAY_RETENTION.f(), days);
      }

      float fear = row.fear() > 0.0F ? row.fear() * keep : row.fear();
      float anger = row.anger() > 0.0F ? row.anger() * keep : row.anger();
      return new SocialBook.Opinion(like, fear, anger, row.familiarity(), row.bond(), row.ritual());
   }

   private void press(long now, Predicate<UUID> inMind) {
      int ceiling = MemorySheet.recentRows();
      if (this.book.size() > ceiling) {
         this.say(null, "PRESS over the working tier " + this.tiers() + " ceiling=" + ceiling);
         List<UUID> order = new ArrayList<>(this.book.keySet());
         order.sort(this.leastKnownFirst(now));

         for (UUID id : order) {
            if (this.book.size() <= ceiling) {
               return;
            }

            SocialBook.Opinion row = this.book.get(id);
            if (row != null && !(row.bond() > 0.0F) && !inMind.test(id)) {
               this.putAway(id, now);
            }
         }
      }
   }

   private Comparator<UUID> leastKnownFirst(long fallback) {
      return Comparator.<UUID>comparingDouble(id -> this.of(id).familiarity())
         .thenComparingDouble(id -> Math.max(0.0F, this.of(id).like()) + this.of(id).bond())
         .thenComparingLong(id -> this.seenAt(id, fallback));
   }

   private long seenAt(UUID id, long fallback) {
      Long when = this.seen.get(id);
      if (when != null) {
         return when;
      } else {
         this.seen.put(id, fallback);
         return fallback;
      }
   }

   private void consolidate(UUID id, long now) {
      SocialBook.Opinion row = this.book.remove(id);
      if (row != null) {
         this.kept.remove(id);
         this.kept.put(id, new SocialBook.Memory(row, this.kinds.remove(id), this.bands.get(id), now));
         this.decided.remove(id);
         this.say(id, "ROW put away " + this.told(row) + " band=" + (this.bands.get(id) == null ? "-" : this.bands.get(id).type()) + " " + this.tiers());
         int ceiling = MemorySheet.keptRows();

         while (this.kept.size() > ceiling && !this.kept.isEmpty()) {
            this.letGo(this.leastKept());
         }
      }
   }

   private UUID leastKept() {
      UUID least = null;
      SocialBook.Memory leastMemory = null;

      for (Entry<UUID, SocialBook.Memory> entry : this.kept.entrySet()) {
         SocialBook.Opinion row = entry.getValue().row();
         if (leastMemory == null
            || row.familiarity() < leastMemory.row().familiarity()
            || row.familiarity() == leastMemory.row().familiarity()
               && Math.max(0.0F, row.like()) + row.bond() < Math.max(0.0F, leastMemory.row().like()) + leastMemory.row().bond()) {
            least = entry.getKey();
            leastMemory = entry.getValue();
         }
      }

      return least;
   }

   private void letGo(UUID id) {
      SocialBook.Memory gone = this.kept.remove(id);
      if (gone != null) {
         this.say(id, "ROW evicted from long-term memory " + this.told(gone.row()) + " " + this.tiers());
         if (gone.kind() != null) {
            this.taught.merge(gone.kind(), part(gone.row()), SocialBook::plus);
         }

         this.seen.remove(id);
      }
   }

   @Nullable
   public Relation band(UUID id) {
      Relation band = this.bands.get(id);
      if (band != null) {
         return band;
      } else {
         SocialBook.Memory memory = this.kept.get(id);
         return memory == null ? null : memory.band();
      }
   }

   public List<UUID> acquaintances() {
      List<UUID> all = new ArrayList<>(this.book.keySet());

      for (UUID id : this.kept.keySet()) {
         if (!this.book.containsKey(id)) {
            all.add(id);
         }
      }

      all.sort(Comparator.<UUID>comparingLong(idx -> this.seen.getOrDefault(idx, Long.MIN_VALUE)).reversed());
      return all;
   }

   public long lastSeen(UUID id) {
      return this.seen.getOrDefault(id, Long.MIN_VALUE);
   }

   @Nullable
   public String kindOf(UUID id) {
      String kind = this.kinds.get(id);
      if (kind != null) {
         return kind;
      } else {
         SocialBook.Memory memory = this.kept.get(id);
         return memory == null ? null : memory.kind();
      }
   }

   public void holdBand(UUID id, Relation relation) {
      switch (relation.type()) {
         case UNCOMFORTABLE:
         case IGNORES:
         case PACK:
            if (this.book.containsKey(id)) {
               this.bands.put(id, relation);
            }
            break;
         default:
            this.bands.remove(id);
      }
   }

   public SocialBook.Opinion of(UUID id) {
      return this.book.getOrDefault(id, SocialBook.Opinion.NONE);
   }

   public SocialBook.Opinion remembered(UUID id) {
      SocialBook.Opinion row = this.book.get(id);
      SocialBook.Memory memory = this.kept.get(id);
      if (memory == null) {
         return row == null ? SocialBook.Opinion.NONE : row;
      } else if (row != null && row.familiarity() >= memory.row().familiarity()) {
         return row;
      } else {
         return this.clock == Long.MIN_VALUE ? memory.row() : worn(memory.row(), memory.band() != null, this.clock - this.unseenSince(id));
      }
   }

   public boolean knows(UUID id) {
      return this.book.containsKey(id);
   }

   private void put(UUID id, SocialBook.Opinion row) {
      if (this.book.put(id, row) == null) {
         this.say(id, "ROW opened " + this.told(row) + " " + this.tiers());
      }

      this.stamp(id);
   }

   private void stamp(UUID id) {
      if (this.clock != Long.MIN_VALUE) {
         this.seen.putIfAbsent(id, this.clock);
      }
   }

   private static float earned(float like, float gain) {
      return like < 0.0F && gain > 0.0F ? gain * SocialBookTuning.GRUDGE_PAY.f() : gain;
   }

   public void note(UUID id, float likeDelta, float fearDelta) {
      SocialBook.Opinion was = this.working(id);
      float absorb = 1.0F - SocialBookTuning.STICKINESS.f() * was.familiarity();
      this.put(
         id,
         was.withLike(was.like() + earned(was.like(), likeDelta * absorb))
            .withFear(was.fear() + fearDelta * absorb)
            .knownBetter(SocialBookTuning.FAMILIARITY_PER_NOTE.f())
      );
   }

   public void fed(UUID id, float amount, float fearShare) {
      SocialBook.Opinion was = this.working(id);
      float liked = Mth.clamp(was.like(), 0.0F, 1.0F);
      float gain = amount * Mth.lerp(liked, 1.0F, SocialBookTuning.FEED_FLOOR_SHARE.f());
      this.put(
         id,
         was.withLike(was.like() + earned(was.like(), gain))
            .withFear(eased(was.fear(), gain * fearShare))
            .knownBetter(SocialBookTuning.FAMILIARITY_PER_NOTE.f())
      );
   }

   public void courted(UUID id, float like, float familiarity) {
      SocialBook.Opinion was = this.working(id);
      float paid = Math.max(0.0F, like) + Math.max(0.0F, familiarity);
      this.put(
         id,
         was.withLike(was.like() + earned(was.like(), like))
            .withFear(eased(was.fear(), paid * CourtshipTuning.FEAR_MELT.f()))
            .withAnger(eased(was.anger(), paid * CourtshipTuning.FEAR_MELT.f()), was.ritual())
            .knownBetter(Math.max(0.0F, familiarity))
      );
   }

   public void introduce(UUID id, float fear, float anger, boolean ritual) {
      SocialBook.Opinion was = this.row(id);
      if (was == null || !(was.familiarity() > 0.0F) && was.fear() == 0.0F && was.anger() == 0.0F) {
         this.put(id, (was == null ? SocialBook.Opinion.NONE : was).withFear(fear).withAnger(anger, ritual));
      }
   }

   public void betrayed(UUID id, float cost) {
      SocialBook.Opinion was = this.working(id);
      this.put(id, was.withLike(was.like() - Math.max(0.0F, cost)));
   }

   public void rite(UUID id, float like) {
      SocialBook.Opinion was = this.working(id);
      this.put(id, was.withLike(was.like() + Math.max(0.0F, like)).knownBetter(SocialBookTuning.FAMILIARITY_PER_NOTE.f()));
   }

   public void shaken(UUID id, float amount) {
      if (!(amount <= 0.0F)) {
         SocialBook.Opinion was = this.working(id);
         this.put(id, was.withFear(was.fear() + amount));
      }
   }

   public void angered(UUID id, float amount, boolean ritual) {
      if (!(amount <= 0.0F)) {
         SocialBook.Opinion was = this.working(id);
         this.put(id, was.withAnger(was.anger() + amount, ritual));
      }
   }

   public void fearTo(UUID id, float value) {
      SocialBook.Opinion was = this.working(id);
      if (was.fear() != value) {
         this.put(id, was.withFear(value));
      }
   }

   public void angerTo(UUID id, float value, boolean ritual) {
      SocialBook.Opinion was = this.working(id);
      if (was.anger() != value || was.ritual() != ritual) {
         this.put(id, was.withAnger(value, ritual));
      }
   }

   public void atLeast(UUID id, float floor) {
      SocialBook.Opinion was = this.working(id);
      if (was.like() >= floor) {
         this.habituate(id);
      } else {
         this.put(id, was.withLike(floor).knownBetter(SocialBookTuning.FAMILIARITY_PER_NOTE.f()));
      }
   }

   public void stage(UUID id, float like) {
      this.put(id, this.working(id).withLike(like));
   }

   public void habituate(UUID id) {
      SocialBook.Opinion was = this.row(id);
      if (was != null) {
         float step = SocialBookTuning.CALM_STEP.f() * (1.0F + Math.max(0.0F, was.like()) * SocialBookTuning.CALM_LIKE_BOOST.f());
         this.book
            .put(
               id,
               was.knownBetter(SocialBookTuning.FAMILIARITY_PER_NOTE.f()).withFear(eased(was.fear(), step)).withAnger(eased(was.anger(), step), was.ritual())
            );
         this.stamp(id);
      }
   }

   public void soothe(UUID id, float amount) {
      if (!(amount <= 0.0F)) {
         SocialBook.Opinion was = this.row(id);
         if (was != null) {
            this.put(id, was.withFear(eased(was.fear(), amount)).withAnger(eased(was.anger(), amount), was.ritual()));
         }
      }
   }

   private static float eased(float value, float step) {
      return !(step <= 0.0F) && !(value >= step)
         ? Math.min(value, 0.0F) - (step - Math.max(value, 0.0F)) * SocialBookTuning.CALM_PAST_ZERO.f()
         : value - Math.max(0.0F, step);
   }

   public void bonded(UUID id, float gain) {
      if (!(gain <= 0.0F)) {
         SocialBook.Opinion was = this.working(id);
         this.put(id, was.withBond(was.bond() + gain));
      }
   }

   public void seedBond(UUID id, float value) {
      this.put(id, this.working(id).withBond(Math.max(this.working(id).bond(), value)));
   }

   public float highestBond() {
      float highest = 0.0F;

      for (SocialBook.Opinion row : this.book.values()) {
         highest = Math.max(highest, row.bond());
      }

      return highest;
   }

   public void soured(UUID id, float cost) {
      if (!(cost <= 0.0F)) {
         SocialBook.Opinion was = this.working(id);
         this.put(id, was.withLike(was.like() - cost));
      }
   }

   public void decided(UUID id, long gameTime) {
      this.decided.put(id, gameTime);
   }

   public boolean decidedWithin(UUID id, long gameTime, long window) {
      Long when = this.decided.get(id);
      if (when == null) {
         return false;
      } else if (gameTime - when < window) {
         return true;
      } else {
         this.decided.remove(id);
         return false;
      }
   }

   public void age(long now) {
      this.age(now, null);
   }

   public void age(long now, @Nullable UUID exempt) {
      this.age(now, exempt, id -> false);
   }

   public void age(long now, @Nullable UUID exempt, Predicate<UUID> inMind) {
      this.clock = now;
      if (this.stampsMissing) {
         this.stampsMissing = false;

         for (UUID id : this.book.keySet()) {
            this.seen.putIfAbsent(id, now);
         }
      }

      this.press(now, inMind);
      if (this.lastAged == Long.MIN_VALUE) {
         this.lastAged = now;
      } else {
         long period = MemorySheet.awayTicks();
         if (now - this.lastAged >= period) {
            long previous = this.lastAged;
            this.lastAged = now;
            List<UUID> away = new ArrayList<>();

            for (Entry<UUID, SocialBook.Opinion> entry : this.book.entrySet()) {
               UUID id = entry.getKey();
               if (!id.equals(exempt) && !(entry.getValue().bond() > 0.0F) && !inMind.test(id) && now - this.seenAt(id, previous) >= period) {
                  away.add(id);
               }
            }

            away.sort(this.leastKnownFirst(previous));
            if (!away.isEmpty()) {
               this.say(null, "AWAY pass " + away.size() + " out of sight past " + period + " " + this.tiers());
            }

            for (UUID id : away) {
               this.putAway(id, now);
            }

            this.bands.keySet().removeIf(idx -> !this.book.containsKey(idx) && !this.kept.containsKey(idx));
            this.kinds.keySet().removeIf(idx -> !this.book.containsKey(idx) && !this.kept.containsKey(idx));
            this.seen.keySet().removeIf(idx -> !this.book.containsKey(idx) && !this.kept.containsKey(idx));
         }
      }
   }

   private static boolean keeps(SocialBook.Opinion row) {
      return row.familiarity() >= MemorySheet.keptLine();
   }

   private void putAway(UUID id, long now) {
      SocialBook.Opinion row = this.book.get(id);
      if (row != null) {
         if (keeps(row)) {
            this.consolidate(id, now);
         } else {
            this.drop(id);
         }
      }
   }

   public void forgive(UUID id, float ceiling, long elapsed) {
      if (id != null && elapsed > 0L) {
         SocialBook.Opinion was = this.working(id);
         if (!(was.like() >= ceiling)) {
            this.book.put(id, was.withLike(Math.min(ceiling, was.like() + SocialBookTuning.FORGIVE_LIKE_PER_TICK.f() * (float)elapsed)));
         }
      }
   }

   public void warm(UUID id, float amount, float ceiling) {
      if (!(amount <= 0.0F)) {
         SocialBook.Opinion was = this.working(id);
         float top = Math.min(ceiling, 1.0F);
         if (!(was.like() >= top)) {
            this.put(
               id, was.withLike(Math.min(top, was.like() + amount)).withAnger(eased(was.anger(), amount * SocialBookTuning.WARM_PATIENCE.f()), was.ritual())
            );
         }
      }
   }

   public void forget(UUID id) {
      this.drop(id);
   }

   public int size() {
      return this.book.size();
   }

   public int keptSize() {
      return this.kept.size();
   }

   public boolean stored(UUID id) {
      return this.kept.containsKey(id);
   }

   public void save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (Entry<UUID, SocialBook.Opinion> entry : this.book.entrySet()) {
         CompoundTag row = new CompoundTag();
         SocialBook.Opinion opinion = entry.getValue();
         row.store("Id", net.minecraft.core.UUIDUtil.CODEC, entry.getKey());
         row.putFloat("L", opinion.like());
         row.putFloat("F", opinion.fear());
         row.putFloat("K", opinion.familiarity());
         if (opinion.anger() != 0.0F) {
            row.putFloat("A", opinion.anger());
         }

         if (opinion.bond() > 0.0F) {
            row.putFloat("B", opinion.bond());
         }

         if (opinion.ritual()) {
            row.putBoolean("R", true);
         }

         String kind = this.kinds.get(entry.getKey());
         if (kind != null) {
            row.putString("Kd", kind);
         }

         list.add(row);
      }

      tag.put("Social", list);
      ListTag bouts = new ListTag();

      for (Entry<UUID, Long> entry : this.decided.entrySet()) {
         CompoundTag rowx = new CompoundTag();
         rowx.store("Id", net.minecraft.core.UUIDUtil.CODEC, entry.getKey());
         rowx.putLong("At", entry.getValue());
         bouts.add(rowx);
      }

      if (!bouts.isEmpty()) {
         tag.put("SocialBouts", bouts);
      }

      ListTag held = new ListTag();

      for (Entry<UUID, Relation> entry : this.bands.entrySet()) {
         CompoundTag rowx = new CompoundTag();
         rowx.store("Id", net.minecraft.core.UUIDUtil.CODEC, entry.getKey());
         rowx.putString("T", entry.getValue().type().name());
         rowx.putFloat("I", entry.getValue().intensity());
         held.add(rowx);
      }

      if (!held.isEmpty()) {
         tag.put("SocialBands", held);
      }

      ListTag lessons = new ListTag();

      for (Entry<String, SocialBook.Lean> entry : this.taught.entrySet()) {
         CompoundTag rowx = new CompoundTag();
         rowx.putString("Kd", entry.getKey());
         rowx.putFloat("W", entry.getValue().warmth());
         rowx.putFloat("F", entry.getValue().fear());
         rowx.putFloat("A", entry.getValue().anger());
         lessons.add(rowx);
      }

      if (!lessons.isEmpty()) {
         tag.put("SocialTaught", lessons);
      }

      ListTag stored = new ListTag();

      for (Entry<UUID, SocialBook.Memory> entry : this.kept.entrySet()) {
         CompoundTag rowx = new CompoundTag();
         SocialBook.Opinion opinionx = entry.getValue().row();
         rowx.store("Id", net.minecraft.core.UUIDUtil.CODEC, entry.getKey());
         rowx.putFloat("L", opinionx.like());
         rowx.putFloat("F", opinionx.fear());
         rowx.putFloat("K", opinionx.familiarity());
         if (opinionx.anger() != 0.0F) {
            rowx.putFloat("A", opinionx.anger());
         }

         if (opinionx.bond() > 0.0F) {
            rowx.putFloat("B", opinionx.bond());
         }

         if (opinionx.ritual()) {
            rowx.putBoolean("R", true);
         }

         if (entry.getValue().kind() != null) {
            rowx.putString("Kd", entry.getValue().kind());
         }

         if (entry.getValue().band() != null) {
            rowx.putString("T", entry.getValue().band().type().name());
            rowx.putFloat("I", entry.getValue().band().intensity());
         }

         rowx.putLong("Away", entry.getValue().away());
         stored.add(rowx);
      }

      if (!stored.isEmpty()) {
         tag.put("SocialKept", stored);
      }

      ListTag stamps = new ListTag();

      for (Entry<UUID, Long> entry : this.seen.entrySet()) {
         CompoundTag rowxx = new CompoundTag();
         rowxx.store("Id", net.minecraft.core.UUIDUtil.CODEC, entry.getKey());
         rowxx.putLong("At", entry.getValue());
         stamps.add(rowxx);
      }

      if (!stamps.isEmpty()) {
         tag.put("SocialSeen", stamps);
      }

      tag.putLong("SocialAged", this.lastAged);
   }

   public void load(CompoundTag tag) {
      this.book.clear();
      this.kinds.clear();
      ListTag list = tag.getListOrEmpty("Social");

      for (int i = 0; i < list.size(); i++) {
         CompoundTag row = list.getCompoundOrEmpty(i);
         if (row.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            this.book
               .put(
                  row.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null),
                  new SocialBook.Opinion(row.getFloatOr("L", 0.0F), row.getFloatOr("F", 0.0F), row.getFloatOr("A", 0.0F), row.getFloatOr("K", 0.0F), row.getFloatOr("B", 0.0F), row.getBooleanOr("R", false))
               );
            if (row.contains("Kd")) {
               this.kinds.put(row.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null), row.getStringOr("Kd", ""));
            }
         }
      }

      this.loadStandings(tag);
      this.bands.clear();
      ListTag held = tag.getListOrEmpty("SocialBands");

      for (int ix = 0; ix < held.size(); ix++) {
         CompoundTag row = held.getCompoundOrEmpty(ix);
         if (row.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            try {
               this.bands.put(row.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null), new Relation(RelationType.valueOf(row.getStringOr("T", "")), row.getFloatOr("I", 0.0F)));
            } catch (IllegalArgumentException var12) {
            }
         }
      }

      this.taught.clear();
      ListTag lessons = tag.getListOrEmpty("SocialTaught");

      for (int ixx = 0; ixx < lessons.size(); ixx++) {
         CompoundTag row = lessons.getCompoundOrEmpty(ixx);
         this.taught.put(row.getStringOr("Kd", ""), new SocialBook.Lean(row.getFloatOr("W", 0.0F), row.getFloatOr("F", 0.0F), row.getFloatOr("A", 0.0F)));
      }

      this.decided.clear();
      ListTag bouts = tag.getListOrEmpty("SocialBouts");

      for (int ixx = 0; ixx < bouts.size(); ixx++) {
         CompoundTag row = bouts.getCompoundOrEmpty(ixx);
         if (row.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            this.decided.put(row.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null), row.getLongOr("At", 0L));
         }
      }

      this.kept.clear();
      ListTag stored = tag.getListOrEmpty("SocialKept");

      for (int ixxx = 0; ixxx < stored.size(); ixxx++) {
         CompoundTag row = stored.getCompoundOrEmpty(ixxx);
         if (row.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            Relation band = null;
            if (row.contains("T")) {
               try {
                  band = new Relation(RelationType.valueOf(row.getStringOr("T", "")), row.getFloatOr("I", 0.0F));
               } catch (IllegalArgumentException var11) {
                  band = null;
               }
            }

            SocialBook.Memory memory = new SocialBook.Memory(
               new SocialBook.Opinion(row.getFloatOr("L", 0.0F), row.getFloatOr("F", 0.0F), row.getFloatOr("A", 0.0F), row.getFloatOr("K", 0.0F), row.getFloatOr("B", 0.0F), row.getBooleanOr("R", false)),
               row.contains("Kd") ? row.getStringOr("Kd", "") : null,
               band,
               row.getLongOr("Away", 0L)
            );
            if (keeps(memory.row())) {
               this.kept.put(row.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null), memory);
            } else if (memory.kind() != null) {
               this.taught.merge(memory.kind(), part(memory.row()), SocialBook::plus);
            }
         }
      }

      this.seen.clear();
      ListTag stamps = tag.getListOrEmpty("SocialSeen");

      for (int ixxxx = 0; ixxxx < stamps.size(); ixxxx++) {
         CompoundTag row = stamps.getCompoundOrEmpty(ixxxx);
         if (row.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            this.seen.put(row.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null), row.getLongOr("At", 0L));
         }
      }

      this.stampsMissing = this.seen.isEmpty() && !this.book.isEmpty();
      this.clock = Long.MIN_VALUE;
      this.lastAged = tag.contains("SocialAged") ? tag.getLongOr("SocialAged", 0L) : Long.MIN_VALUE;
   }

   private void loadStandings(CompoundTag tag) {
      ListTag list = tag.getListOrEmpty("Standings");

      for (int i = 0; i < list.size(); i++) {
         CompoundTag row = list.getCompoundOrEmpty(i);
         if (row.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            UUID id = row.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
            float intensity = row.getFloatOr("I", 0.0F);
            SocialBook.Opinion was = this.of(id);
            String var8 = row.getStringOr("Type", "");
            switch (var8) {
               case "AFRAID":
                  this.book.put(id, was.withFear(Math.max(was.fear(), intensity)));
                  break;
               case "ATTACKS":
                  this.book.put(id, was.withAnger(Math.max(was.anger(), intensity), false));
                  break;
               case "RIVAL":
                  this.book.put(id, was.withAnger(Math.max(was.anger(), intensity), true));
            }
         }
      }
   }

   public record Lean(float warmth, float fear, float anger) {
      public static final SocialBook.Lean NONE = new SocialBook.Lean(0.0F, 0.0F, 0.0F);
   }

   private record Memory(SocialBook.Opinion row, @Nullable String kind, @Nullable Relation band, long away) {
   }

   public record Opinion(float like, float fear, float anger, float familiarity, float bond, boolean ritual) {
      public static final SocialBook.Opinion NONE = new SocialBook.Opinion(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false);

      SocialBook.Opinion withLike(float value) {
         return new SocialBook.Opinion(Mth.clamp(value, -1.0F, 1.0F), this.fear, this.anger, this.familiarity, this.bond, this.ritual);
      }

      SocialBook.Opinion withFear(float value) {
         return new SocialBook.Opinion(this.like, Mth.clamp(value, -1.0F, 1.0F), this.anger, this.familiarity, this.bond, this.ritual);
      }

      SocialBook.Opinion withAnger(float value, boolean quarrel) {
         return new SocialBook.Opinion(this.like, this.fear, Mth.clamp(value, -1.0F, 1.0F), this.familiarity, this.bond, quarrel);
      }

      SocialBook.Opinion knownBetter(float amount) {
         return new SocialBook.Opinion(this.like, this.fear, this.anger, Mth.clamp(this.familiarity + amount, 0.0F, 1.0F), this.bond, this.ritual);
      }

      SocialBook.Opinion withBond(float value) {
         return new SocialBook.Opinion(this.like, this.fear, this.anger, this.familiarity, Mth.clamp(value, this.bond, 1000.0F), this.ritual);
      }
   }
}

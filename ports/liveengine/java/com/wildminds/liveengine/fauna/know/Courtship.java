package com.wildminds.liveengine.fauna.know;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.api.Checks;
import com.wildminds.liveengine.fauna.api.Delivery;
import com.wildminds.liveengine.fauna.api.ExpressionKey;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.Ladder;
import com.wildminds.liveengine.fauna.api.TamingMatrix;
import com.wildminds.liveengine.fauna.api.Valence;
import com.wildminds.liveengine.fauna.identity.Temper;
import com.wildminds.liveengine.fauna.identity.Trait;

public final class Courtship {
   public static final int ACCEPTED = 0;
   public static final int FAMILIAR = 1;
   public static final int RIDE = 2;
   private final Map<UUID, Integer> rungs = new HashMap<>();
   private final Map<UUID, Integer> catches = new HashMap<>();
   private final Map<UUID, Integer> games = new HashMap<>();
   private final Map<UUID, Integer> hits = new HashMap<>();
   private final Map<UUID, Integer> bucks = new HashMap<>();
   private final Map<UUID, Courtship.Ask> asks = new HashMap<>();
   private final Map<UUID, int[]> company = new HashMap<>();
   private final Map<UUID, float[]> banked = new HashMap<>();
   private final Map<UUID, Integer> closed = new HashMap<>();
   private final Map<UUID, EnumSet<Courtship.Act>> full = new HashMap<>();
   private final ActMemory memory = new ActMemory(CourtshipTuning.HAD_HALF_LIFE_TICKS.i());
   private final Set<UUID> tolerated = new HashSet<>();
   private final Set<UUID> touched = new HashSet<>();
   private long lastPassAge = -1L;
   private long age;
   private static final String KEY = "Climb";

   public int rung(UUID courter) {
      return this.rungs.getOrDefault(courter, 0);
   }

   public int size() {
      return this.rungs.size();
   }

   public static int length(boolean rideable) {
      return rideable ? 3 : 2;
   }

   public boolean complete(UUID courter, boolean rideable) {
      return this.rung(courter) >= length(rideable);
   }

   public int observe(UUID courter, boolean pack, float familiarity, float line, boolean rideable, Courtship.Rite rite) {
      int length = length(rideable);
      int rung = this.rung(courter);
      if (rung < length && pack) {
         while (rung < length && rung < 2) {
            boolean holds = rung == 0 || familiarity >= line;
            if (!holds) {
               break;
            }

            this.pass(courter, rideable, rite);
            rung = this.rung(courter);
         }

         return rung;
      } else {
         return rung;
      }
   }

   public void forget(UUID courter) {
      this.rungs.remove(courter);
      this.asks.remove(courter);
      this.bucks.remove(courter);
      this.catches.remove(courter);
      this.games.remove(courter);
      this.hits.remove(courter);
      this.company.remove(courter);
      this.banked.remove(courter);
      this.closed.remove(courter);
      this.full.remove(courter);
      this.memory.forget(courter);
      this.tolerated.remove(courter);
      this.touched.remove(courter);
   }

   public boolean touched(UUID courter) {
      return this.touched.contains(courter);
   }

   public void touch(UUID courter) {
      this.touched.add(courter);
   }

   public static boolean handOut(@Nullable Ladder.StageDef stage) {
      return stage != null && stage.check().engages() == Check.Engagement.TOUCH && stage.item() == null && !stage.crouched();
   }

   public boolean tolerated(UUID courter, boolean holds) {
      if (holds) {
         return this.tolerated.add(courter);
      } else {
         this.tolerated.remove(courter);
         return false;
      }
   }

   public Courtship.Kept together(UUID courter, Courtship.Act act, boolean near, boolean aloft, long ticks) {
      int step = (int)Math.max(0L, ticks);
      if (this.asks(courter, act)) {
         int[] run = this.company.computeIfAbsent(courter, c -> new int[2]);
         if (!near) {
            if (aloft) {
               run[1] += step;
            }

            return Courtship.Kept.NOTHING;
         } else {
            int paid = Math.min(step + run[1], CourtshipTuning.COMPANY_TICKS.i() - run[0]);
            run[0] += paid;
            run[1] = 0;
            boolean full = run[0] >= CourtshipTuning.COMPANY_TICKS.i();
            if (full) {
               this.company.remove(courter);
            }

            return new Courtship.Kept(paid, full);
         }
      } else {
         this.company.remove(courter);
         return near && step > 0 ? new Courtship.Kept(step, false) : Courtship.Kept.NOTHING;
      }
   }

   private boolean asks(UUID courter, Courtship.Act act) {
      Courtship.Ask ask = this.asks.get(courter);
      return ask != null && !ask.done() && sameAct(actOf(ask.check()), act);
   }

   private void bank(UUID courter, Courtship.Act act, float units) {
      float[] bank = this.banked.computeIfAbsent(courter, c -> new float[Courtship.Act.values().length]);

      for (bank[act.slot()] += Mth.clamp(units, 0.0F, 1.0F); bank[act.slot()] >= 1.0F; bank[act.slot()]--) {
         this.counts(courter)[act.slot()]++;
      }
   }

   public boolean approached(UUID courter, long ticks) {
      if (this.closed.merge(courter, (int)Math.max(ticks, 0L), Integer::sum) < CourtshipTuning.CAREFUL_TICKS.i()) {
         return false;
      } else {
         this.closed.remove(courter);
         return true;
      }
   }

   public boolean sated(UUID courter, Courtship.Act act) {
      float given = this.had(courter, act);
      EnumSet<Courtship.Act> acts = this.full.computeIfAbsent(courter, c -> EnumSet.noneOf(Courtship.Act.class));
      if (given >= CourtshipTuning.SATED_HAD.f()) {
         acts.add(act);
      } else if (given < CourtshipTuning.SATED_CLEAR.f()) {
         acts.remove(act);
      }

      return acts.contains(act);
   }

   public float had(UUID courter, Courtship.Act act) {
      return this.memory.had(courter, act.slot(), this.age);
   }

   private float[] counts(UUID courter) {
      return this.memory.counts(courter, this.age);
   }

   private float[] ignored(UUID courter) {
      return this.memory.passed(courter);
   }

   private float[] spent(UUID courter) {
      float[] given = (float[])this.counts(courter).clone();
      float[] passed = this.ignored(courter);

      for (int i = 0; i < given.length; i++) {
         given[i] += passed[i];
      }

      return given;
   }

   public void age(long age) {
      this.age = age;
   }

   public boolean passedWithin(int ticks) {
      return this.lastPassAge >= 0L && this.age - this.lastPassAge < ticks;
   }

   public void pass(UUID courter, boolean rideable, Courtship.Rite rite) {
      int length = length(rideable);
      int rung = this.rungs.merge(courter, 1, Integer::sum);
      this.lastPassAge = this.age;
      this.trim(courter);
      rite.performed(courter, rung, length);
      if (rung >= length) {
         rite.completed(courter);
      }
   }

   public void forceRung(UUID courter, int target, boolean rideable, Courtship.Rite rite) {
      int want = Mth.clamp(target, 0, length(rideable));
      this.rungs.remove(courter);

      for (int i = 0; i < want; i++) {
         this.pass(courter, rideable, rite);
      }

      if (want == 0) {
         this.rungs.put(courter, 0);
      }
   }

   @Nullable
   public Check asking(UUID courter) {
      Courtship.Ask ask = this.asks.get(courter);
      return ask == null ? null : ask.check();
   }

   @Nullable
   public Check guide(UUID courter, Ladder pool, Wants wants, float hunger, float wary, Temper temper, boolean rideable, boolean present, Courtship.Rite rite) {
      return this.guide(courter, pool, wants, hunger, wary, temper, rideable, present, rite, true);
   }

   public Check guide(
      UUID courter, Ladder pool, Wants wants, float hunger, float wary, Temper temper, boolean rideable, boolean present, Courtship.Rite rite, boolean quarry
   ) {
      return this.guide(courter, pool, wants, hunger, wary, temper, rideable, present, rite, quarry, false);
   }

   public Check guide(
      UUID courter,
      Ladder pool,
      Wants wants,
      float hunger,
      float wary,
      Temper temper,
      boolean rideable,
      boolean present,
      Courtship.Rite rite,
      boolean quarry,
      boolean heldOff
   ) {
      int rung = this.rung(courter);
      List<Check> list = askable(pool, rung, rideable);
      Check heed = first(list, Courtship.Act.HEED);
      list.removeIf(check -> actOf(check) != null && this.sated(courter, actOf(check)));
      if (heldOff) {
         list.removeIf(check -> actOf(check) == Courtship.Act.MEAL);
      }

      Courtship.Ask ask = this.asks.get(courter);
      Check begged = courter.equals(wants.begging()) ? first(list, Courtship.Act.MEAL) : null;
      if (begged == null && (wary > 0.0F || courter.equals(wants.sniffing()))) {
         begged = heed;
      }

      if (ask != null && !ask.done() && this.outwaited(ask, begged)) {
         this.ignored(courter)[actOf(ask.check()).ordinal()]++;
         ask = new Courtship.Ask(ask.rung(), ask.check(), ask.told(), true, ask.since());
      }

      List<Check> open = open(list, wants, hunger, wary, quarry);
      if (ask != null && !ask.done() && ask.rung() == rung && (list.contains(ask.check()) || ask.check() == begged)) {
         Courtship.Act asked = actOf(ask.check());
         boolean lapsed = asked != null && asked.situational() && desire(asked, wants, hunger, wary, quarry) <= CourtshipTuning.DESIRE_FLOOR.f();
         Check instead = begged != null ? begged : (lapsed ? choose(open, wants, hunger, wary, temper, this.spent(courter), quarry) : null);
         if (instead == null || instead == ask.check()) {
            if (present && !ask.told()) {
               this.asks.put(courter, new Courtship.Ask(rung, ask.check(), true, false, ask.since()));
               rite.asks(courter, ask.check());
            }

            return ask.check();
         }
      }

      Check next = begged != null ? begged : choose(answeredOff(open, ask), wants, hunger, wary, temper, this.spent(courter), quarry);
      if (next == null) {
         this.asks.remove(courter);
         return null;
      } else {
         if (keepsCompany(actOf(next))) {
            this.company.remove(courter);
         }

         if (actOf(next) == Courtship.Act.HEED) {
            this.closed.remove(courter);
         }

         this.asks.put(courter, new Courtship.Ask(rung, next, present, false, this.age));
         if (present) {
            rite.asks(courter, next);
         }

         return next;
      }
   }

   private static List<Check> open(List<Check> list, Wants wants, float hunger, float wary, boolean quarry) {
      List<Check> open = new ArrayList<>(list);
      open.removeIf(check -> {
         Courtship.Act act = actOf(check);
         return act != null && (act == Courtship.Act.REST || act.situational()) && desire(act, wants, hunger, wary, quarry) <= 0.0F;
      });
      return open;
   }

   private boolean outwaited(Courtship.Ask ask, @Nullable Check begged) {
      Courtship.Act act = actOf(ask.check());
      return act != null && act.waits() && begged != ask.check() && this.age - ask.since() >= CourtshipTuning.ASK_PATIENCE_TICKS.i();
   }

   @Nullable
   private static Check first(List<Check> list, Courtship.Act act) {
      for (Check check : list) {
         if (actOf(check) == act) {
            return check;
         }
      }

      return null;
   }

   private static List<Check> answeredOff(List<Check> list, @Nullable Courtship.Ask ask) {
      if (ask != null && ask.done()) {
         List<Check> rest = new ArrayList<>(list);
         rest.removeIf(check -> sameAct(actOf(check), actOf(ask.check())));
         return rest.isEmpty() ? list : rest;
      } else {
         return list;
      }
   }

   private static boolean sameAct(@Nullable Courtship.Act a, @Nullable Courtship.Act b) {
      return a == b || keepsCompany(a) && keepsCompany(b);
   }

   public boolean answered(UUID courter, Courtship.Act act) {
      Courtship.Ask ask = this.asks.get(courter);
      if (ask != null && !ask.done()) {
         if (!sameAct(actOf(ask.check()), act)) {
            return false;
         } else {
            this.asks.put(courter, new Courtship.Ask(ask.rung(), ask.check(), ask.told(), !act.repeats(), act.repeats() ? this.age : ask.since()));
            return true;
         }
      } else {
         return false;
      }
   }

   public static List<Check> askable(Ladder pool, int rung, boolean rideable) {
      List<Check> out = new ArrayList<>();
      if (rung >= length(rideable)) {
         return out;
      } else {
         for (Ladder.StageDef stage : pool.stages()) {
            Check.Engagement engages = stage.check().engages();

            boolean fits = switch (rung) {
               case 0 -> engages == Check.Engagement.APPROACH
                  || engages == Check.Engagement.FEEDING
                  || engages == Check.Engagement.HUNT_TOGETHER
                  || engages == Check.Engagement.GIFT;
               case 1 -> engages != Check.Engagement.APPROACH && engages != Check.Engagement.RODEO && engages != Check.Engagement.DEFEND;
               default -> engages == Check.Engagement.RODEO;
            };
            if (fits) {
               out.add(stage.check());
            }
         }

         return out;
      }
   }

   @Nullable
   static Check choose(List<Check> list, Wants wants, float hunger, float wary, Temper temper, float[] given, boolean quarry) {
      Check best = null;
      float most = -1.0F;

      for (Check check : list) {
         Courtship.Act act = actOf(check);
         float want = act == null ? 1.0F : desire(act, wants, hunger, wary, quarry);
         float score = act == null
            ? 1.0F
            : Math.max(want, CourtshipTuning.IDLE_WANT.f())
               * weight(receptivity(act, temper))
               * (float)Math.pow(CourtshipTuning.HAD_ASK_RETAIN.f(), given[act.slot()]);
         if (score > most) {
            most = score;
            best = check;
         }
      }

      return best;
   }

   public static boolean keepsCompany(@Nullable Courtship.Act act) {
      return act == Courtship.Act.REST || act == Courtship.Act.WALK;
   }

   public static boolean possible(Courtship.Act act, boolean asleep, boolean aloft) {
      if (keepsCompany(act)) {
         return true;
      } else {
         return asleep ? false : !aloft || act == Courtship.Act.HUNT_TOGETHER;
      }
   }

   public static float desire(Courtship.Act act, Wants wants, float hunger, float wary) {
      return desire(act, wants, hunger, wary, true);
   }

   public static float desire(Courtship.Act act, Wants wants, float hunger, float wary, boolean quarry) {
      return Mth.clamp(switch (act) {
         case MEAL, PREY -> hunger;
         case TOUCH -> wants.company();
         case TAG, SPAR -> wants.content();
         case HEED -> wary;
         case DEFEND, RIDE, COMPANY -> 0.0F;
         case REST -> wants.want() == Wants.Want.TIRED ? 1.0F : 0.0F;
         case WALK -> wants.want() == Wants.Want.RESTLESS ? 1.0F : wants.content();
         case HUNT_TOGETHER -> quarry ? hunger : 0.0F;
         case GIFT -> wants.laden() ? 0.0F : wants.content();
         case FREED -> 0.0F;
      }, 0.0F, 1.0F);
   }

   public boolean playing(UUID courter) {
      return this.rung(courter) >= 1;
   }

   public boolean atMount(UUID courter, boolean rideable) {
      return rideable && this.rung(courter) == 2;
   }

   public boolean caught(UUID courter, int target) {
      int landed = this.catches.merge(courter, 1, Integer::sum);
      if (landed < Math.max(1, target)) {
         return false;
      } else {
         this.catches.remove(courter);
         this.games.merge(courter, 1, Integer::sum);
         return true;
      }
   }

   public int catchesBy(UUID courter) {
      return this.catches.getOrDefault(courter, 0);
   }

   public int gamesBy(UUID courter) {
      return this.games.getOrDefault(courter, 0);
   }

   public boolean sparred(UUID courter, int target) {
      int landed = this.hits.merge(courter, 1, Integer::sum);
      if (landed < Math.max(1, target)) {
         return false;
      } else {
         this.hits.remove(courter);
         return true;
      }
   }

   public int hitsBy(UUID courter) {
      return this.hits.getOrDefault(courter, 0);
   }

   public boolean bucked(UUID courter, int target, boolean rideable, Courtship.Rite rite) {
      if (!this.atMount(courter, rideable)) {
         return false;
      } else {
         int landed = this.bucks.merge(courter, 1, Integer::sum);
         if (landed < Math.max(1, target)) {
            rite.bucked(courter, landed, target);
            return false;
         } else {
            this.bucks.remove(courter);
            this.pass(courter, rideable, rite);
            return true;
         }
      }
   }

   public int bucksBy(UUID courter) {
      return this.bucks.getOrDefault(courter, 0);
   }

   public static Courtship.TouchFace faceOf(@Nullable Valence groom, @Nullable Ladder.StageDef stage, boolean fits, int heldTicks, boolean playing) {
      if (playing) {
         return Courtship.TouchFace.CATCH;
      } else if (groom == Valence.HATES) {
         return Courtship.TouchFace.INTRUSION;
      } else if (stage == null || !fits || stage.check().engages() != Check.Engagement.TOUCH) {
         return Courtship.TouchFace.DECLINE;
      } else {
         return heldTicks < stage.holdTicks() ? Courtship.TouchFace.HOLDING : Courtship.TouchFace.CHECK;
      }
   }

   public static Courtship.TouchFace petFace(@Nullable Valence groom, boolean pack) {
      return groom != Valence.HATES && pack ? Courtship.TouchFace.CHECK : Courtship.TouchFace.INTRUSION;
   }

   @Nullable
   public static Courtship.Act actOf(Check check) {
      return switch (check.engages()) {
         case APPROACH -> Courtship.Act.HEED;
         case FEEDING -> check.fedBy().contains(Delivery.PREY) ? Courtship.Act.PREY : Courtship.Act.MEAL;
         case TOUCH -> Courtship.Act.TOUCH;
         case TAG -> Courtship.Act.TAG;
         case SPAR -> Courtship.Act.SPAR;
         case DEFEND -> Courtship.Act.DEFEND;
         case RODEO -> null;
         case REST -> Courtship.Act.REST;
         case WALK -> Courtship.Act.WALK;
         case HUNT_TOGETHER -> Courtship.Act.HUNT_TOGETHER;
         case GIFT -> Courtship.Act.GIFT;
      };
   }

   public Courtship.Pay court(SocialBook social, UUID courter, Courtship.Act act, float units, Temper temper, Wants wants, float want, boolean asked) {
      return this.court(social, courter, act, units, temper, wants, want, asked, true);
   }

   public Courtship.Pay court(
      SocialBook social, UUID courter, Courtship.Act act, float units, Temper temper, Wants wants, float want, boolean asked, boolean closes
   ) {
      if (closes ? !this.answered(courter, act) : !this.asks(courter, act)) {
         if (act != Courtship.Act.DEFEND) {
            want = 0.0F;
            asked = false;
         }
      } else {
         want = 1.0F;
         asked = true;
      }

      SocialBook.Opinion opinion = social.of(courter);
      float fresh = units > 0.0F ? raw(act, units, temper, want, 0.0F, Math.max(0.0F, opinion.fear())) : 0.0F;
      if (this.sated(courter, act)) {
         social.soothe(courter, fresh * CourtshipTuning.FEAR_MELT.f());
         return Courtship.Pay.NOTHING;
      } else {
         float memory = this.had(courter, act);
         Courtship.Pay pay = pay(act, units, temper, want, asked, memory, Math.max(0.0F, opinion.fear()), opinion, this.playing(courter));
         if (pay.like() + pay.familiarity() > 0.0F) {
            if (act.food()) {
               pay = this.sitting(courter, pay, raw(act, units, temper, want, memory, Math.max(0.0F, opinion.fear())));
            } else if (keepsCompany(act)) {
               this.bank(courter, act, units);
            } else {
               this.counts(courter)[act.slot()] += Mth.clamp(units, 0.0F, 1.0F);
            }

            this.sated(courter, act);
         }

         social.courted(courter, pay.like(), pay.familiarity());
         social.soothe(courter, Math.max(0.0F, fresh - pay.like() - pay.familiarity()) * CourtshipTuning.FEAR_MELT.f());
         return pay;
      }
   }

   public Courtship.Pay freed(SocialBook social, UUID courter) {
      float like = Courtship.Act.FREED.base() * (1.0F - this.had(courter, Courtship.Act.FREED));
      this.counts(courter)[Courtship.Act.FREED.slot()]++;
      social.courted(courter, like, 0.0F);
      return new Courtship.Pay(like, 0.0F, false);
   }

   private Courtship.Pay sitting(UUID courter, Courtship.Pay pay, float worth) {
      float[] counted = this.counts(courter);
      float room = CourtshipTuning.SITTING_WORTH.f() * Math.max(0.0F, 1.0F - counted[Courtship.Act.MEAL.slot()] / 3.74F);
      float eaten = Math.min(worth, room);
      counted[Courtship.Act.MEAL.slot()] += 3.74F * eaten / CourtshipTuning.SITTING_WORTH.f();
      float keep = worth <= 0.0F ? 0.0F : eaten / worth;
      return new Courtship.Pay(pay.like() * keep, pay.familiarity() * keep, pay.asked());
   }

   public static float receptivity(Courtship.Act act, Temper temper) {
      return Mth.clamp(switch (act) {
         case MEAL -> (temper.get(Trait.SYMPATHY) + 1.0F - temper.get(Trait.AGGRESSION)) / 2.0F;
         case PREY -> temper.get(Trait.AGGRESSION);
         case TOUCH -> temper.get(Trait.SYMPATHY);
         case TAG -> temper.get(Trait.ENERGY);
         case SPAR -> (temper.get(Trait.DOMINANCE) + temper.get(Trait.AGGRESSION)) / 2.0F;
         case HEED -> (temper.get(Trait.DOMINANCE) + temper.get(Trait.NERVOUSNESS)) / 2.0F;
         case DEFEND -> 1.0F - temper.get(Trait.BRAVERY);
         case RIDE -> temper.get(Trait.ENERGY);
         case COMPANY -> temper.get(Trait.SYMPATHY);
         case REST -> (temper.get(Trait.SYMPATHY) + 1.0F - temper.get(Trait.NERVOUSNESS)) / 2.0F;
         case WALK -> temper.get(Trait.ENERGY);
         case HUNT_TOGETHER -> temper.get(Trait.AGGRESSION);
         case GIFT -> (temper.get(Trait.ENERGY) + temper.get(Trait.SYMPATHY)) / 2.0F;
         case FREED -> 1.0F;
      }, 0.0F, 1.0F);
   }

   public static float weight(float receptivity) {
      return CourtshipTuning.WEIGHT.at(Mth.clamp(receptivity, 0.0F, 1.0F));
   }

   public static boolean asked(float want) {
      return want >= CourtshipTuning.ASK_LINE.f();
   }

   public static boolean asksToPlay(float content, Temper temper) {
      return content >= CourtshipTuning.PLAY_ASK.f() * (1.0F - temper.get(Trait.ENERGY));
   }

   public static float beg(float craving, float hunger) {
      float h = Mth.clamp(hunger, 0.0F, 1.0F);
      return Mth.clamp(craving, 0.0F, 1.0F) * (1.0F - CourtshipTuning.HUNGER_SHARE.f() + CourtshipTuning.HUNGER_SHARE.f() * h);
   }

   public static float preyCraving(TamingMatrix matrix) {
      Valence row = matrix.act("live_prey");
      if (row == null) {
         return 0.66F;
      } else {
         return switch (row) {
            case CRAVES, LIKES -> 1.0F;
            case DISLIKES, HATES -> 0.0F;
            default -> 0.66F;
         };
      }
   }

   public static Courtship.Pay pay(
      Courtship.Act act, float units, Temper temper, float want, boolean asked, float had, float fear, SocialBook.Opinion opinion, boolean accepted
   ) {
      if (units <= 0.0F) {
         return Courtship.Pay.NOTHING;
      } else if (!act.liking() && !accepted) {
         return Courtship.Pay.NOTHING;
      } else {
         float paid = raw(act, units, temper, want, had, fear);
         if (!act.liking()) {
            return new Courtship.Pay(0.0F, paid * dim(opinion.familiarity()), asked);
         } else {
            float familiarity = accepted ? paid * CourtshipTuning.LIKE_FAMILIARITY.f() * dim(opinion.familiarity()) : 0.0F;
            return new Courtship.Pay(paid * dim(opinion.like()), familiarity, asked);
         }
      }
   }

   public static float raw(Courtship.Act act, float units, Temper temper, float want, float had, float fear) {
      float w = weight(receptivity(act, temper));
      float ask = (CourtshipTuning.UNASKED_SHARE.f() + (1.0F - CourtshipTuning.UNASKED_SHARE.f()) * Mth.clamp(want, 0.0F, 1.0F))
         * (1.0F - Mth.clamp(had, 0.0F, 1.0F));
      float pace = act.liking() ? 1.0F : CourtshipTuning.KNOWING_PACE.f();
      return act.base() * pace * units * w * ask * damp(fear);
   }

   public static Courtship.Pay company(float minutes, boolean following, Temper temper, float fear, SocialBook.Opinion opinion, float packLine) {
      if (minutes <= 0.0F) {
         return Courtship.Pay.NOTHING;
      } else {
         float scale = damp(fear) * (following ? CourtshipTuning.COMPANY_FOLLOW.f() : 1.0F);
         float familiarity = familiarityLine(temper) / companyMinutes(temper) * minutes * scale;
         float known = Mth.clamp(opinion.familiarity() + familiarity, 0.0F, 1.0F);
         float like = Math.min(Math.max(0.0F, packLine - opinion.like()), CourtshipTuning.WARM_PER_FAMILIARITY.f() * known * scale * minutes);
         return new Courtship.Pay(like, familiarity, true);
      }
   }

   public static float companyMinutes(Temper temper) {
      return CourtshipTuning.COMPANY_MINUTES.at(comfort(temper));
   }

   public static float damp(float fear) {
      return 1.0F - Mth.clamp(fear, 0.0F, 1.0F) * CourtshipTuning.FEAR_DAMP.f();
   }

   static float dim(float value) {
      return Mth.lerp(Mth.clamp(value, 0.0F, 1.0F), 1.0F, SocialBookTuning.FEED_FLOOR_SHARE.f());
   }

   public static float comfort(Temper temper) {
      return comfort(temper.get(Trait.DOMINANCE), temper.get(Trait.NERVOUSNESS), temper.get(Trait.SYMPATHY));
   }

   public static float comfort(float dominance, float nervousness, float sympathy) {
      return Mth.clamp((dominance + nervousness + 1.0F - sympathy) / 3.0F, 0.0F, 1.0F);
   }

   public static float familiarityLine(Temper temper) {
      return familiarityLine(comfort(temper));
   }

   public static float familiarityLine(float comfort) {
      return Mth.clamp(
         CourtshipTuning.FAMILIAR_LINE.at(Mth.clamp(comfort, 0.0F, 1.0F)), CourtshipTuning.FAMILIAR_LINE_MIN.f(), CourtshipTuning.FAMILIAR_LINE_MAX.f()
      );
   }

   public static int catchTarget(Temper temper) {
      return catchTarget(temper.get(Trait.ENERGY), temper.get(Trait.NERVOUSNESS));
   }

   public static int catchTarget(float energy, float nervousness) {
      float t = Mth.clamp((energy + nervousness) / 2.0F, 0.0F, 1.0F);
      return CourtshipTuning.TAG_CATCHES_MIN.i()
         + Math.min(CourtshipTuning.TAG_CATCHES_SPREAD.i(), (int)Math.floor(t * (CourtshipTuning.TAG_CATCHES_SPREAD.i() + 1)));
   }

   public static int sparTarget(Temper temper) {
      return sparTarget(temper.get(Trait.AGGRESSION), temper.get(Trait.DOMINANCE));
   }

   public static int sparTarget(float aggression, float dominance) {
      float t = Mth.clamp((aggression + dominance) / 2.0F, 0.0F, 1.0F);
      return CourtshipTuning.SPAR_HITS_MIN.i()
         + Math.min(CourtshipTuning.SPAR_HITS_SPREAD.i(), (int)Math.floor(t * (CourtshipTuning.SPAR_HITS_SPREAD.i() + 1)));
   }

   public static int buckTarget(Temper temper) {
      return buckTarget(temper.get(Trait.AGGRESSION), temper.get(Trait.DOMINANCE));
   }

   public static int buckTarget(float aggression, float dominance) {
      float t = Mth.clamp((aggression + dominance) / 2.0F, 0.0F, 1.0F);
      return CourtshipTuning.BUCKS_MIN.i() + Math.min(CourtshipTuning.BUCKS_SPREAD.i(), (int)Math.floor(t * (CourtshipTuning.BUCKS_SPREAD.i() + 1)));
   }

   private void trim(UUID justWritten) {
      if (this.rungs.size() > BendTuning.REMEMBERED_INDIVIDUALS.i()) {
         UUID lowest = null;
         int least = Integer.MAX_VALUE;

         for (Entry<UUID, Integer> entry : this.rungs.entrySet()) {
            if (!entry.getKey().equals(justWritten) && entry.getValue() < least) {
               least = entry.getValue();
               lowest = entry.getKey();
            }
         }

         if (lowest != null) {
            this.rungs.remove(lowest);
         }
      }
   }

   public void save(CompoundTag tag) {
      ListTag list = new ListTag();
      Set<UUID> pairs = new LinkedHashSet<>(this.rungs.keySet());
      pairs.addAll(this.asks.keySet());
      pairs.addAll(this.bucks.keySet());
      pairs.addAll(this.touched);

      for (UUID courter : pairs) {
         CompoundTag row = new CompoundTag();
         row.store("Id", net.minecraft.core.UUIDUtil.CODEC, courter);
         row.putInt("R", this.rung(courter));
         if (this.bucks.containsKey(courter)) {
            row.putInt("B", this.bucks.get(courter));
         }

         if (this.touched.contains(courter)) {
            row.putBoolean("T", true);
         }

         Courtship.Ask ask = this.asks.get(courter);
         if (ask != null && !ask.done() && ask.rung() == this.rung(courter)) {
            row.putString("A", ask.check().id());
         }

         list.add(row);
      }

      tag.put("Climb", list);
   }

   public void load(CompoundTag tag) {
      this.rungs.clear();
      this.asks.clear();
      this.bucks.clear();
      this.touched.clear();
      ListTag list = tag.getListOrEmpty("Climb");

      for (int i = 0; i < list.size(); i++) {
         CompoundTag row = list.getCompoundOrEmpty(i);
         if (row.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            UUID id = row.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
            int rung = Math.max(0, row.getIntOr("R", 0));
            if (rung > 0 || !row.contains("A")) {
               this.rungs.put(id, rung);
            }

            if (row.contains("B")) {
               this.bucks.put(id, row.getIntOr("B", 0));
            }

            if (row.getBooleanOr("T", false)) {
               this.touched.add(id);
            }

            Checks.byId(row.getStringOr("A", "")).ifPresent(check -> this.asks.put(id, new Courtship.Ask(rung, check, false, false, this.age)));
         }
      }
   }

   public static enum Act {
      MEAL(true, CourtshipTuning.FEED_LIKE.f()),
      PREY(true, CourtshipTuning.FEED_LIKE.f()),
      DEFEND(true, CourtshipTuning.DEFEND_LIKE.f()),
      HEED(true, CourtshipTuning.HEED_LIKE.f()),
      TOUCH(false, CourtshipTuning.TOUCH_FAMILIARITY.f()),
      TAG(false, CourtshipTuning.TAG_FAMILIARITY.f()),
      SPAR(false, CourtshipTuning.SPAR_FAMILIARITY.f()),
      REST(false, CourtshipTuning.TOUCH_FAMILIARITY.f()),
      WALK(false, CourtshipTuning.TAG_FAMILIARITY.f()),
      HUNT_TOGETHER(true, CourtshipTuning.HUNT_TOGETHER_LIKE.f()),
      GIFT(true, CourtshipTuning.GIFT_LIKE.f()),
      RIDE(true, CourtshipTuning.RIDE_PAY.f()),
      COMPANY(true, CourtshipTuning.COMPANY_PAY.f()),
      FREED(true, CourtshipTuning.FREED_LIKE.f());

      private final boolean liking;
      private final float base;

      private Act(boolean liking, float base) {
         this.liking = liking;
         this.base = base;
      }

      public boolean situational() {
         return this == HUNT_TOGETHER || this == PREY || this == GIFT || this == HEED;
      }

      public boolean food() {
         return this == MEAL || this == PREY;
      }

      int slot() {
         return this.food() ? MEAL.ordinal() : this.ordinal();
      }

      public boolean waits() {
         return this == MEAL || this == PREY || this == GIFT || this == HEED;
      }

      public boolean repeats() {
         return this == MEAL || this == HEED;
      }

      public boolean liking() {
         return this.liking;
      }

      public float base() {
         return this.base;
      }
   }

   private record Ask(int rung, Check check, boolean told, boolean done, long since) {
   }

   public record Kept(int ticks, boolean answers) {
      public static final Courtship.Kept NOTHING = new Courtship.Kept(0, false);
   }

   public record Pay(float like, float familiarity, boolean asked) {
      public static final Courtship.Pay NOTHING = new Courtship.Pay(0.0F, 0.0F, false);

      public void shown(Halter halter, UUID courter, Consumer<ExpressionKey> moment) {
         if (!(this.like + this.familiarity <= 0.0F)) {
            moment.accept(ExpressionKey.body(this.asked ? ExpressionKey.Body.TOUCH_ACCEPT : ExpressionKey.Body.TOUCH_DECLINE));
            if (this.asked) {
               halter.tellAskAnswered(courter);
            }
         }
      }
   }

   public interface Rite {
      Courtship.Rite NONE = (courter, rung, length) -> {};

      void performed(UUID var1, int var2, int var3);

      default void completed(UUID courter) {
      }

      default void bucked(UUID courter, int landed, int target) {
      }

      default void asks(UUID courter, Check check) {
      }
   }

   public static enum TouchFace {
      INTRUSION,
      DECLINE,
      HOLDING,
      CHECK,
      CATCH;
   }
}

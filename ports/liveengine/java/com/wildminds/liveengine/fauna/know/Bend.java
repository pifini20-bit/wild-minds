package com.wildminds.liveengine.fauna.know;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.api.Relation;
import com.wildminds.liveengine.fauna.api.RelationType;

public final class Bend {
   private Bend() {
   }

   public static float fightShare(float bravery, float aggression, boolean cornered) {
      float mettle = 0.5F * (Mth.clamp(bravery, 0.0F, 1.0F) + Mth.clamp(aggression, 0.0F, 1.0F));
      float line = cornered ? BendTuning.CORNERED_LINE.f() : BendTuning.FIGHT_LINE.f();
      return Mth.clamp((mettle - line + BendTuning.FIGHT_BAND.f()) / (2.0F * BendTuning.FIGHT_BAND.f()), 0.0F, 1.0F);
   }

   public static float pressRise(float lead, float pressure, float warmth, long elapsed) {
      float target = Mth.clamp(pressure, 0.0F, 1.0F) * (1.0F - Mth.clamp(warmth, 0.0F, 1.0F));
      return !(target <= lead) && elapsed > 0L ? (float)((1.0 - Math.pow(1.0 - MannerTuning.PRESS_RISE_PER_TICK, elapsed)) * (target - lead)) : 0.0F;
   }

   public static float condition(float health) {
      float floor = 0.35F;
      return floor + (1.0F - floor) * Mth.clamp(health, 0.0F, 1.0F);
   }

   public static float woundFear(float severity, float share, float health, float gain) {
      return severity * (1.0F - share + share * (1.0F - Mth.clamp(health, 0.0F, 1.0F))) * gain;
   }

   public static float goodwill(float like, float familiarity, Relation held) {
      float grown = like < 0.0F ? 0.0F : Mth.clamp(like + familiarity, 0.0F, 1.0F);
      return held.type() == RelationType.PACK ? Math.max(grown, Mth.clamp(held.intensity(), 0.0F, 1.0F)) : grown;
   }

   public static float strayKept(float goodwill, float angerAtMark) {
      return (1.0F - Mth.clamp(goodwill, 0.0F, 1.0F)) * (1.0F - Mth.clamp(angerAtMark, 0.0F, 1.0F));
   }

   public static boolean isFighting(RelationType type) {
      return type == RelationType.RIVAL || type == RelationType.ATTACKS;
   }

   public static boolean tolerates(Relation held, float like) {
      return isNegative(held.type()) && like >= packLine(held.intensity());
   }

   public static float packLine(Relation held) {
      return packLine(held, 0.0F);
   }

   public static float packLine(Relation held, float aloofness) {
      float plain = packLine(held.intensity());
      return !isNegative(held.type())
         ? plain
         : Math.min(plain + held.intensity() * BendTuning.TOLERANCE_SPAN.f(), BendTuning.TOLERANCE_PACK_MAX.f())
            + held.intensity() * Mth.clamp(aloofness, 0.0F, 1.0F);
   }

   public static float ignoreLine(Relation held, float aloofness) {
      return Math.min((packLine(held.intensity()) + packLine(held, aloofness)) / 2.0F, BendTuning.TOLERANCE_PACK_MAX.f());
   }

   public static Relation projection(Relation underlying, Relation live, float like) {
      return projection(underlying, live, like, 0.0F);
   }

   public static Relation projection(Relation underlying, Relation live, float like, float aloofness) {
      if (!isNegative(underlying.type())) {
         if (like >= packLine(underlying)) {
            return new Relation(RelationType.PACK, Mth.clamp(like, 0.0F, 1.0F));
         } else if ((live.type() == RelationType.PACK || live.type() == RelationType.IGNORES) && underlying.type() != live.type()) {
            return like >= packLine(underlying) - BendTuning.BEFRIEND_SLACK.f() ? live : underlying;
         } else {
            return live;
         }
      } else {
         int held = band(live.type());
         int reached = like >= packLine(underlying, aloofness)
            ? 3
            : (like >= ignoreLine(underlying, aloofness) ? 2 : (like >= packLine(underlying.intensity()) ? 1 : 0));
         int band = held > reached && like >= bandLine(underlying, held, aloofness) - BendTuning.BEFRIEND_SLACK.f() ? held : reached;

         return switch (band) {
            case 1 -> new Relation(RelationType.UNCOMFORTABLE, underlying.intensity());
            case 2 -> new Relation(RelationType.IGNORES, 0.0F);
            case 3 -> new Relation(RelationType.PACK, Mth.clamp(like, 0.0F, 1.0F));
            default -> held == 0 ? live : underlying;
         };
      }
   }

   private static int band(RelationType type) {
      return switch (type) {
         case UNCOMFORTABLE -> 1;
         case IGNORES -> 2;
         case PACK -> 3;
         default -> 0;
      };
   }

   private static float bandLine(Relation underlying, int band, float aloofness) {
      return switch (band) {
         case 2 -> ignoreLine(underlying, aloofness);
         case 3 -> packLine(underlying, aloofness);
         default -> packLine(underlying.intensity());
      };
   }

   public static Relation unanswered(Relation species, boolean answers, boolean pressing, float share) {
      if (!answers && !pressing && !(share >= 1.0F)) {
         return switch (species.type()) {
            case UNCOMFORTABLE, AFRAID, ATTACKS, RIVAL -> new Relation(species.type(), species.intensity() * Math.max(0.0F, share));
            default -> species;
         };
      } else {
         return species;
      }
   }

   public static Relation toyedWith(Relation underlying, Relation live, Wants wants, float hunger) {
      if (underlying.type() != RelationType.EATS) {
         return live;
      } else {
         boolean toy = live.type() == RelationType.PLAYS_WITH;
         if (live.type() != RelationType.EATS && !toy) {
            return live;
         } else if (wants.rough() && wants.playWant() > hunger) {
            return toy ? live : new Relation(RelationType.PLAYS_WITH, underlying.intensity());
         } else {
            return toy ? underlying : live;
         }
      }
   }

   public static float packLine(float heldIntensity) {
      return Mth.clamp(heldIntensity, BendTuning.PACK_LINE_FLOOR.f(), SocialBookTuning.PERMANENT_BAND.f());
   }

   public static boolean uneasy(RelationType type) {
      return isNegative(type) || type == RelationType.UNCOMFORTABLE;
   }

   public static boolean isPressable(RelationType type) {
      return isNegative(type) || type == RelationType.EATS || type == RelationType.IGNORES || type == RelationType.UNCOMFORTABLE;
   }

   public static Relation defendingFriend(Relation current, float severity, boolean sameSpecies) {
      RelationType type = sameSpecies ? RelationType.RIVAL : RelationType.ATTACKS;
      return new Relation(type, Mth.clamp(Math.max(current.type() == type ? current.intensity() : 0.0F, BendTuning.DEFEND_FLOOR.f() + severity), 0.0F, 1.0F));
   }

   public static Relation urgedOn(Relation current, float word, boolean sameSpecies) {
      float worth = Mth.clamp(word, 0.0F, 1.0F);
      if (worth <= 0.0F) {
         return current;
      } else {
         RelationType type = sameSpecies ? RelationType.RIVAL : RelationType.ATTACKS;
         return new Relation(type, Math.max(current.type() == type ? current.intensity() : 0.0F, worth));
      }
   }

   public static Relation calledOff(Relation current, float word) {
      if (current.type() != RelationType.ATTACKS && current.type() != RelationType.RIVAL) {
         return current;
      } else {
         float intensity = Math.max(0.0F, current.intensity() - Mth.clamp(word, 0.0F, 1.0F));
         return intensity == current.intensity() ? current : new Relation(current.type(), intensity);
      }
   }

   public static Relation peaceful(Relation live) {
      return !isFighting(live.type()) && live.type() != RelationType.EATS ? live : new Relation(RelationType.AFRAID, live.intensity());
   }

   public static boolean isNegative(RelationType type) {
      return type == RelationType.AFRAID || isFighting(type);
   }

   public static Relation kindWord(Relation species, SocialBook.Lean lean) {
      if (species.type() == RelationType.EATS) {
         return species;
      } else {
         float sour = Math.max(lean.fear(), lean.anger());
         float net = lean.warmth() - sour;
         if (net > 0.0F) {
            Relation warmed = projection(species, species, net);
            return warmed.type() == RelationType.PACK && species.type() != RelationType.PACK ? new Relation(RelationType.IGNORES, 0.0F) : warmed;
         } else {
            float soured = -net;
            if (isNegative(species.type()) ? !(soured <= species.intensity()) : !(soured < BendTuning.PACK_LINE_FLOOR.f())) {
               RelationType quarrel = species.type() == RelationType.RIVAL ? RelationType.RIVAL : RelationType.ATTACKS;
               return new Relation(lean.fear() >= lean.anger() ? RelationType.AFRAID : quarrel, Mth.clamp(soured, 0.0F, 1.0F));
            } else {
               return species;
            }
         }
      }
   }
}

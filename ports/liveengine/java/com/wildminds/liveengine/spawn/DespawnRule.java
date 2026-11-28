package com.wildminds.liveengine.spawn;

import javax.annotation.Nullable;

public final class DespawnRule {
   private DespawnRule() {
   }

   public static boolean mayDespawn(DespawnRule.Facts facts) {
      return refusal(facts) == null;
   }

   public static int unwatched(int ticks, double nearestPlayer, SpawnSettings.Despawn despawn) {
      if (nearestPlayer <= despawn.safeRadius()) {
         return 0;
      } else {
         return ticks == Integer.MAX_VALUE ? ticks : ticks + 1;
      }
   }

   public static boolean timeUp(int ticks, double roll, SpawnSettings.Despawn despawn) {
      return ticks >= despawn.unwatchedTicks() && roll < despawn.chancePerTick();
   }

   public static double survives(int before, long gap, SpawnSettings.Despawn despawn) {
      long over = Math.max(0L, before + gap - Math.max((long)before, (long)despawn.unwatchedTicks()));
      if (over == 0L || despawn.chancePerTick() <= 0.0) {
         return 1.0;
      } else {
         return despawn.chancePerTick() >= 1.0 ? 0.0 : Math.exp(over * Math.log1p(-despawn.chancePerTick()));
      }
   }

   public static boolean likelyGone(long away, SpawnSettings.Despawn despawn) {
      return survives(0, away, despawn) < 0.5;
   }

   public static boolean lasting(DespawnRule.Facts facts) {
      return facts.roosted() || facts.tame() || facts.persistent() || facts.courted() || facts.held() || facts.paired();
   }

   @Nullable
   public static String refusal(DespawnRule.Facts facts) {
      if (facts.roosted()) {
         return "holds a roost";
      } else if (facts.tame()) {
         return "tame";
      } else if (facts.persistent()) {
         return "persistent";
      } else if (facts.courted()) {
         return "a player has started taming it";
      } else if (facts.held()) {
         return "leashed";
      } else if (facts.paired()) {
         return "in a pair session";
      } else {
         return facts.lifeTicks() < 600L ? "younger than one spawn period" : null;
      }
   }

   public record Facts(boolean roosted, boolean tame, boolean persistent, boolean courted, boolean held, boolean paired, long lifeTicks) {
   }
}

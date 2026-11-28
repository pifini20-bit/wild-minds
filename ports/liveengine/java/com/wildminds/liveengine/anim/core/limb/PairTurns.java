package com.wildminds.liveengine.anim.core.limb;

public final class PairTurns {
   private final boolean[] waiting;
   private final boolean[] asked;

   public PairTurns(int feet) {
      this.waiting = new boolean[feet];
      this.asked = new boolean[feet];
   }

   public boolean allows(int i, GaitPlan plan, FootStep[] feet, boolean held, boolean dragged) {
      int p = i < plan.pair.length ? plan.pair[i] : -1;
      if (p < 0 || held) {
         return true;
      } else if (feet[p].mode == FootStep.Mode.PACED) {
         return false;
      } else if (this.waiting[i] && !dragged) {
         this.asked[p] = true;
         return false;
      } else {
         return true;
      }
   }

   public boolean asked(int i) {
      return this.asked[i];
   }

   public void stepped(int i, GaitPlan plan) {
      this.waiting[i] = true;
      this.asked[i] = false;
      int p = i < plan.pair.length ? plan.pair[i] : -1;
      if (p >= 0) {
         this.waiting[p] = false;
      }
   }

   public void pass(int i, GaitPlan plan) {
      this.asked[i] = false;
      int p = i < plan.pair.length ? plan.pair[i] : -1;
      if (p >= 0) {
         this.waiting[p] = false;
      }
   }
}

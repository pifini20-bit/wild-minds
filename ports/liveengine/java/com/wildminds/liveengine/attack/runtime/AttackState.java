package com.wildminds.liveengine.attack.runtime;

public interface AttackState {
   int getCooldown();

   void setCooldown(int var1);

   float getChargeScale();

   void setChargeScale(float var1);

   int getPhase();

   void setPhase(int var1);

   int getTimer();

   void setTimer(int var1);

   boolean isActive();

   void setActive(boolean var1);

   float getFuel();

   void setFuel(float var1);
}

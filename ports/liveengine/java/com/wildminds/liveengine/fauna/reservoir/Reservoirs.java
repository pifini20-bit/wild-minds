package com.wildminds.liveengine.fauna.reservoir;

import net.minecraft.nbt.CompoundTag;
import com.wildminds.liveengine.fauna.api.AnimalHandle;

public final class Reservoirs {
   public static final String HUNGER = "hunger";
   public static final String FATIGUE = "fatigue";
   public static final String COMPANY = "company";
   private float hunger;
   private float fatigue;
   private float company;
   private static final String FATIGUE_KEY = "Sleep";

   public void refresh(AnimalHandle handle, boolean inCompany) {
      this.hunger = clamp(handle.hungerLevel());
      float spent = clamp(handle.fatigueLevel());
      this.fatigue = clamp(
         handle.asleep()
            ? this.fatigue - ReservoirTuning.SLEEP_RESTORE_PER_REFRESH.f()
            : this.fatigue + 8.3333335E-4F * (1.0F + spent * ReservoirTuning.EXERTION.f())
      );
      this.company = clamp(inCompany ? this.company - 0.016666668F : this.company + 0.0033333334F);
   }

   public void fatigueTo(float level) {
      this.fatigue = clamp(Math.max(this.fatigue, level));
   }

   public float fatigue() {
      return this.fatigue;
   }

   public void save(CompoundTag tag) {
      tag.putFloat("Sleep", this.fatigue);
   }

   public void load(CompoundTag tag) {
      this.fatigue = clamp(tag.getFloatOr("Sleep", 0.0F));
   }

   public float level(String name) {
      if ("hunger".equals(name)) {
         return this.hunger;
      } else if ("fatigue".equals(name)) {
         return this.fatigue;
      } else {
         return "company".equals(name) ? this.company : 0.0F;
      }
   }

   private static float clamp(float value) {
      return Float.isNaN(value) ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
   }
}

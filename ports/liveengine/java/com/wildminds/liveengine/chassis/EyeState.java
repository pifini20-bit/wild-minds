package com.wildminds.liveengine.chassis;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.body.anim.binding.AnimSignalSync;

public final class EyeState {
   static final float EASE = 0.15F;
   private float mood;
   private float moodO;

   void tick(FaunaBase body) {
      this.moodO = this.mood;
      float target = AnimSignalSync.regardOf(body.getSyncedSocialSignalsPacked());
      this.mood = this.mood + (target - this.mood) * 0.15F;
   }

   public float mood(float partialTick) {
      return Mth.lerp(partialTick, this.moodO, this.mood);
   }
}

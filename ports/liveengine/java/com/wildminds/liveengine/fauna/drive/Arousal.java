package com.wildminds.liveengine.fauna.drive;

import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Representation;

public final class Arousal {
   private Arousal() {
   }

   public static float arousal(DriveContext context) {
      return Mth.clamp(Math.max(WarnDrive.fearShadow(context), Math.max(WarnDrive.warShadow(context), WarnDrive.rivalShadow(context))), 0.0F, 1.0F);
   }

   public static float anger(DriveContext context) {
      float worst = 0.0F;

      for (Representation rep : context.known()) {
         worst = Math.max(worst, rep.heat() * Mth.clamp(rep.presence(), 0.0F, 1.0F));
      }

      return Mth.clamp(worst, 0.0F, 1.0F);
   }

   public static float absorption(DriveContext context) {
      float t = Mth.clamp((context.trait(Trait.BRAVERY) + context.trait(Trait.AGGRESSION)) / 2.0F, 0.0F, 1.0F);
      return Mth.lerp(t, 0.4F, 0.95F);
   }

   public static float appetite(DriveContext context) {
      return Mth.clamp(1.0F - arousal(context) * absorption(context), 0.0F, 1.0F);
   }
}

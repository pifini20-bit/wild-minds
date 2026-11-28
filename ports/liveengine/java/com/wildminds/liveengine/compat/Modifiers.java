package com.wildminds.liveengine.compat;

import net.minecraft.world.entity.LivingEntity;
import com.wildminds.liveengine.compat.v26.ModifiersImpl;

public final class Modifiers {
   private Modifiers() {
   }

   public static void scaleFlyingSpeed(LivingEntity body, String name, double share, boolean on) {
      ModifiersImpl.scaleFlyingSpeed(body, name, share, on);
   }
}

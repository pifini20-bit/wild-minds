package pifini20bit.dominanceambitionbookofdragons.compat;

import net.minecraft.world.effect.MobEffect;
import pifini20bit.dominanceambitionbookofdragons.compat.v20.StillnessImpl;

public final class Stillness {
   private Stillness() {
   }

   public static void addTo(MobEffect effect, String key) {
      StillnessImpl.addTo(effect, key);
   }
}

package pifini20bit.dominanceambitionbookofdragons.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import pifini20bit.dominanceambitionbookofdragons.compat.Stillness;

public final class ParalysisEffect extends MobEffect {
   public ParalysisEffect() {
      super(MobEffectCategory.HARMFUL, 13217850);
      Stillness.addTo(this, "paralysis");
   }
}

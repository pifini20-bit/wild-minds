package pifini20bit.dominanceambitionbookofdragons.compat;

import net.minecraft.world.entity.Mob;
import pifini20bit.dominanceambitionbookofdragons.compat.v20.PathCostsImpl;

public final class PathCosts {
   private PathCosts() {
   }

   public static void applyDragon(Mob mob) {
      PathCostsImpl.applyDragon(mob);
   }
}

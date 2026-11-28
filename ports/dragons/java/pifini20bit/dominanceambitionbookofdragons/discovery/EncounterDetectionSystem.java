package pifini20bit.dominanceambitionbookofdragons.discovery;

import net.minecraft.world.entity.player.Player;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class EncounterDetectionSystem {
   private static final double ENCOUNTER_RANGE = 32.0;
   private static final double ENCOUNTER_RANGE_SQ = 1024.0;

   public static boolean shouldMarkEncountered(Player player, DragonBase dragon) {
      double distanceSq = player.distanceToSqr(dragon);
      return distanceSq <= 1024.0;
   }

   public static DragonType getDragonType(DragonBase dragon) {
      return dragon.getDragonType();
   }
}

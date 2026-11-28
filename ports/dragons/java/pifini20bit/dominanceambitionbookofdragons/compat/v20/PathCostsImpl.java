package pifini20bit.dominanceambitionbookofdragons.compat.v20;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.BlockPathTypes;

public final class PathCostsImpl {
   private PathCostsImpl() {
   }

   public static void applyDragon(Mob mob) {
      mob.setPathfindingMalus(BlockPathTypes.WATER, -1.0F);
      mob.setPathfindingMalus(BlockPathTypes.WATER_BORDER, 8.0F);
      mob.setPathfindingMalus(BlockPathTypes.UNPASSABLE_RAIL, 0.0F);
   }
}

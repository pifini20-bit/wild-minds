package pifini20bit.dominanceambitionbookofdragons.client;

import net.minecraft.client.player.Input;
import net.minecraft.world.entity.player.Player;
import pifini20bit.dominanceambitionbookofdragons.effect.Paralysis;

public final class ParalysisInput {
   private ParalysisInput() {
   }

   public static void still(Player player, Input input) {
      if (Paralysis.is(player)) {
         input.forwardImpulse = 0.0F;
         input.leftImpulse = 0.0F;
         input.up = false;
         input.down = false;
         input.left = false;
         input.right = false;
         input.jumping = false;
      }
   }
}

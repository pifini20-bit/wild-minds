package pifini20bit.dominanceambitionbookofdragons.client;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Player;
import pifini20bit.dominanceambitionbookofdragons.effect.Paralysis;

public final class ParalysisInput {
   private ParalysisInput() {
   }

   public static void still(Player player, ClientInput input) {
      if (Paralysis.is(player)) {
         // 26.2 keeps the movement as a vector and the keys as a record
         input.moveVector = net.minecraft.world.phys.Vec2.ZERO;
         net.minecraft.world.entity.player.Input keys = input.keyPresses;
         input.keyPresses = new net.minecraft.world.entity.player.Input(false, false, false, false, false, keys.shift(), keys.sprint());
      }
   }
}

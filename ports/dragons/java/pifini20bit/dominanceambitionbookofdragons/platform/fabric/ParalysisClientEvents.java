package pifini20bit.dominanceambitionbookofdragons.platform.fabric;

import com.wildminds.port.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import pifini20bit.dominanceambitionbookofdragons.client.ParalysisInput;

/** A paralysed player's movement input is stilled (client). */
final class ParalysisClientEvents {
   private ParalysisClientEvents() {
   }

   static void register() {
      NeoForge.EVENT_BUS.addListener(MovementInputUpdateEvent.class, event -> ParalysisInput.still(event.getEntity(), event.getInput()));
   }
}

package pifini20bit.dominanceambitionbookofdragons.client.util;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookOfDragonsScreen;

public class BookOfDragonsClientHelper {
   public static void openBookScreen(UUID dragonUUID) {
      Minecraft.getInstance().gui.setScreen(new BookOfDragonsScreen(dragonUUID));
   }
}

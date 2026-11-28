package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class BookTips {
   private BookTips() {
   }

   public static List<Component> stat(String shortName) {
      String key = "book.dominanceambitionbookofdragons.stat." + shortName.toLowerCase(Locale.ROOT);
      return List.of(Component.translatable(key), Component.translatable(key + ".tip"));
   }

   public static List<Component> trait(String trait) {
      String key = "book.dominanceambitionbookofdragons.trait." + trait;
      return List.of(Component.translatable(key), Component.translatable(key + ".tip"));
   }
}

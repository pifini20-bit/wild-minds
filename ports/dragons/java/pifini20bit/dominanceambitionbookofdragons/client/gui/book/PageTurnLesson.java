package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.platform.Services;
import org.slf4j.Logger;

public final class PageTurnLesson {
   private static final Logger LOGGER = Logs.get("PageTurnLesson");
   private static final String KEY = "page_turn";
   private static Boolean learned;

   private PageTurnLesson() {
   }

   public static boolean learned() {
      if (learned == null) {
         learned = read();
      }

      return learned;
   }

   public static void learn() {
      if (!learned()) {
         learned = true;
         JsonObject out = new JsonObject();
         out.addProperty("page_turn", true);

         try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), out + "\n");
         } catch (IOException var2) {
            LOGGER.warn("[PageTurnLesson] cannot write {}: {}", file(), var2.getMessage());
         }
      }
   }

   private static boolean read() {
      Path file = file();
      if (!Files.isRegularFile(file)) {
         return false;
      } else {
         try {
            JsonElement root = JsonParser.parseString(Files.readString(file));
            return root.isJsonObject() && root.getAsJsonObject().has("page_turn") && root.getAsJsonObject().get("page_turn").getAsBoolean();
         } catch (RuntimeException | IOException var2) {
            return false;
         }
      }
   }

   private static Path file() {
      return Services.platform().configDir().resolve("dominanceambitionbookofdragons").resolve("book_lessons.json");
   }
}

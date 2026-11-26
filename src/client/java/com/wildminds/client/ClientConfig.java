package com.wildminds.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** How this player sees Wild Minds (config/wildminds-client.json): the bubbles and the villagers' status tags. */
public final class ClientConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("wildminds-client.json");
   public static ClientConfig get = new ClientConfig();

   /** Speech bubbles over villagers (and animals' marks). */
   public boolean bubbles = true;
   /** Animals' marks ("!", "?", a note). */
   public boolean emotes = true;
   /** How far off bubbles are shown (blocks). */
   public double range = 24.0;
   /** How big the bubbles are (1 as made). */
   public double scale = 1.0;
   /** Bubbles seen through walls (else only those in sight). */
   public boolean throughWalls = false;
   /** A villager's status tag (name, trade, mood, what they are doing): "look" (the one you look at), "near" (all within 6 blocks), "off". */
   public String statusTags = "look";

   public static void load() {
      try {
         if (Files.exists(FILE)) {
            ClientConfig c = GSON.fromJson(Files.readString(FILE), ClientConfig.class);
            if (c != null) {
               get = c;
            }
         }

         Files.createDirectories(FILE.getParent());
         Files.writeString(FILE, GSON.toJson(get));
      } catch (Exception e) {
         get = new ClientConfig();
      }
   }
}

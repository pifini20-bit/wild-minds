package pifini20bit.dominanceambitionbookofdragons.entity.data;

import java.util.Set;
import com.wildminds.liveengine.body.CompiledFiles;

public final class CompiledFolders {
   private static final String SADDLE = "_lvl1saddle";
   private static final Set<String> OWN = Set.of("", "_nbd", "_coat");
   private static final Set<String> PROJECTILES = Set.of("magma_shot", "plasma_bolt");

   private CompiledFolders() {
   }

   public static void install() {
      CompiledFiles.folders(CompiledFolders::folder);
   }

   static String folder(String key) {
      if (key.endsWith("_lvl1saddle")) {
         return "equipment/saddles/" + key.substring(0, key.length() - "_lvl1saddle".length()) + "/";
      } else if (key.endsWith("_plush")) {
         return "plush/";
      } else if (PROJECTILES.contains(key)) {
         return "projectiles/";
      } else {
         for (DragonType type : DragonType.values()) {
            String id = type.getSerializedName();
            if (key.startsWith(id)) {
               if (OWN.contains(key.substring(id.length()))) {
                  return "dragons/";
               }

               if (key.startsWith(id + "_")) {
                  return "equipment/attachments/";
               }
            }
         }

         return null;
      }
   }
}

package pifini20bit.dominanceambitionbookofdragons.entity.component;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import com.wildminds.liveengine.anim.core.clip.ClipSource;
import com.wildminds.liveengine.anim.core.model.RigFile;
import com.wildminds.liveengine.body.CompiledFiles;
import com.wildminds.liveengine.body.SpeciesAssets;

public final class EatWindow {
   public static final int FALLBACK_TICKS = 47;
   public static final int BLEND_TICKS = 6;
   public static final int LEAD_TICKS = 8;
   private static final String CLIP = "eat";
   private static final float TICKS_PER_SECOND = 20.0F;
   private static final Map<String, Integer> CACHE = new HashMap<>();

   private EatWindow() {
   }

   public static synchronized int ticks(String species) {
      return CACHE.computeIfAbsent(species, EatWindow::read);
   }

   private static int ticksOf(double seconds) {
      return Math.max(1, Math.round((float)seconds * 20.0F)) + 8;
   }

   private static int read(String species) {
      try {
         byte var10;
         try (InputStream in = SpeciesAssets.openFor("dominanceambitionbookofdragons", EatWindow.class, CompiledFiles.rig(species))) {
            if (in == null) {
               return 47;
            }

            String name = "animation." + species + ".eat";

            for (ClipSource clip : RigFile.read(in.readAllBytes()).clips()) {
               if (clip.name().equals(name)) {
                  return clip.length() > 0.0 ? ticksOf(clip.length()) : 47;
               }
            }

            var10 = 47;
         }

         return var10;
      } catch (RuntimeException | IOException var8) {
         return 47;
      }
   }
}

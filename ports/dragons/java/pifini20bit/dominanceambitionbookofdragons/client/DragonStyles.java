package pifini20bit.dominanceambitionbookofdragons.client;

import com.wildminds.liveengine.body.CompiledFiles;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.render.CompiledBodies;
import com.wildminds.liveengine.render.CompiledBodies.Look;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;

public final class DragonStyles {
   private static final String NBD = "_nbd";

   private DragonStyles() {
   }

   public static void install() {
      CompiledBodies.looks(key -> ModClientConfig.isNbd(key) ? nbd(key) : null);
   }

   private static Look nbd(String dragon) {
      String look = dragon + "_nbd";
      return new Look(look, look, SpeciesAssets.locate("textures/entity/genetics/" + look + "/base.png"));
   }

   public static boolean hasNbd(String dragon) {
      return SpeciesAssets.findClient(CompiledFiles.rig(dragon + "_nbd")).isPresent();
   }
}

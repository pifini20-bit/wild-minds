package pifini20bit.dominanceambitionbookofdragons.client.gui.riderpose;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.function.Predicate;
import com.wildminds.liveengine.body.anim.binding.AnimSignals;
import com.wildminds.liveengine.ride.render.RiderAnimator;
import com.wildminds.liveengine.ride.render.RiderPoseProfile;
import com.wildminds.liveengine.ride.render.RiderPoses;
import net.minecraft.client.Minecraft;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;

public final class RiderPoser {
   private RiderPoser() {
   }

   public static DragonBase mount() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof DragonBase d ? d : null;
   }

   public static Predicate<String> signals() {
      return name -> AnimSignals.scalarIndex(name) >= 0;
   }

   public static RiderPoseProfile profileFor(String species) {
      RiderPoseProfile p = RiderPoses.get(species);
      if (p == null) {
         p = RiderPoseProfile.parse(JsonParser.parseString("{}").getAsJsonObject(), signals());
         RiderPoses.putLive(species, p);
      }

      return p;
   }

   public static String speciesOf(DragonBase dragon) {
      return RiderAnimator.species(dragon);
   }

   private static List<Path> candidates(String species) {
      String rel = "src/main/resources/assets/dominanceambitionbookofdragons/rider_poses/" + species + ".json";
      Path game = Minecraft.getInstance().gameDirectory.toPath().resolve("rider_poses").resolve(species + ".json");
      return List.of(Paths.get(rel), Paths.get("..", rel), Paths.get("../..", rel), game);
   }

   public static String save(String species, RiderPoseProfile profile) {
      String text = profile.write();

      try {
         List<Path> paths = candidates(species);

         for (Path p : paths) {
            if (Files.exists(p)) {
               String out = Files.readString(p).contains("\r\n") ? text.replace("\n", "\r\n") : text;
               Files.writeString(p, out);
               return "wrote " + p.toAbsolutePath().normalize();
            }
         }

         for (Path px : paths) {
            if (px.getParent() != null && Files.isDirectory(px.getParent())) {
               Files.writeString(px, text);
               return "created " + px.toAbsolutePath().normalize();
            }
         }

         Path game = paths.get(paths.size() - 1);
         Files.createDirectories(game.getParent());
         Files.writeString(game, text);
         return "created " + game.toAbsolutePath().normalize();
      } catch (IOException var7) {
         return "write failed: " + var7.getMessage();
      }
   }

   public static String reload(String species) {
      for (Path p : candidates(species)) {
         if (Files.exists(p)) {
            try {
               RiderPoseProfile profile = RiderPoseProfile.parse(JsonParser.parseString(Files.readString(p)).getAsJsonObject(), signals());
               RiderPoses.putLive(species, profile);
               return "reloaded "
                  + species
                  + " from "
                  + p.toAbsolutePath().normalize()
                  + (profile.report().isEmpty() ? " (clean)" : " - " + profile.report().size() + " report line(s)");
            } catch (RuntimeException | IOException var4) {
               return "reload failed: " + var4.getMessage();
            }
         }
      }

      return species + ".json not found in the source tree or the game folder's rider_poses";
   }
}

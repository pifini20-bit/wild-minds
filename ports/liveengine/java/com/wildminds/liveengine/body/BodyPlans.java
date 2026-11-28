package com.wildminds.liveengine.body;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.model.RigFile;
import com.wildminds.liveengine.anim.core.model.convert.BedrockConverter;
import com.wildminds.liveengine.body.anim.binding.BindingSource;
import com.wildminds.liveengine.body.grip.GripSpec;
import com.wildminds.liveengine.platform.Logs;

public final class BodyPlans {
   private static final Logger LOGGER = Logs.get();
   private static final Map<String, BodyPlan> PLANS = new ConcurrentHashMap<>();
   private static final Map<String, GripSpec> GRIPS = new ConcurrentHashMap<>();
   private static final Map<String, Integer> PUSH_OFF = new ConcurrentHashMap<>();

   private BodyPlans() {
   }

   public static BodyPlan of(String species) {
      return PLANS.computeIfAbsent(species, BodyPlans::load);
   }

   public static void invalidate() {
      PLANS.clear();
      PUSH_OFF.clear();
      GRIPS.clear();
   }

   public static GripSpec grip(String species) {
      return GRIPS.computeIfAbsent(species, BodyPlans::loadGrip);
   }

   private static GripSpec loadGrip(String species) {
      String path = "animation_bindings/" + species + ".json";

      try {
         JsonObject root = read(species, null, species);
         if (root == null) {
            return GripSpec.NONE;
         } else {
            JsonObject rig = root.has("rig") && root.get("rig").isJsonObject() ? root.getAsJsonObject("rig") : null;
            JsonObject block = rig != null && rig.has("grip") && rig.get("grip").isJsonObject() ? rig.getAsJsonObject("grip") : null;
            GripSpec spec = GripSpec.parse(block);
            if (block != null) {
               for (String problem : spec.problems()) {
                  LOGGER.warn("[BodyPlans] {} grip: {}", species, problem);
               }
            }

            return spec;
         }
      } catch (Exception var8) {
         LOGGER.error("[BodyPlans] {} - failed to read the grip of {}: {}", new Object[]{species, path, var8.toString()});
         return GripSpec.NONE;
      }
   }

   public static int pushOffTicks(String species) {
      return PUSH_OFF.computeIfAbsent(species, s -> {
         Integer own = readPushOff(s, null, s);
         if (own != null) {
            return own;
         } else {
            Integer inherited = readPushOff(s, SpeciesAssets.hostOfSpecies(s), "default");
            if (inherited == null) {
               throw new IllegalStateException("animation_bindings/default.json authors no wall_hit.push_off_ticks");
            } else {
               return inherited;
            }
         }
      });
   }

   private static Integer readPushOff(String species, @Nullable String host, String file) {
      String path = "animation_bindings/" + file + ".json";

      try {
         JsonObject root = read(species, host, file);
         if (root == null) {
            return null;
         } else if (root.has("wall_hit") && root.get("wall_hit").isJsonObject()) {
            JsonObject block = root.getAsJsonObject("wall_hit");
            if (!block.has("push_off_ticks")) {
               return null;
            } else {
               try {
                  int ticks = block.get("push_off_ticks").getAsInt();
                  if (ticks < 0) {
                     throw new IllegalArgumentException("negative");
                  } else {
                     return ticks;
                  }
               } catch (RuntimeException var7) {
                  LOGGER.warn("[BodyPlans] {}: wall_hit.push_off_ticks must be a whole number of ticks, got {}", species, block.get("push_off_ticks"));
                  return null;
               }
            }
         } else {
            return null;
         }
      } catch (Exception var8) {
         LOGGER.error("[BodyPlans] {} - failed to read {}: {}", new Object[]{species, path, var8.toString()});
         return null;
      }
   }

   private static BodyPlan load(String species) {
      String path = "animation_bindings/" + species + ".json";

      try {
         JsonObject root = read(species, null, species);
         if (root == null) {
            LOGGER.warn("[BodyPlans] {} has no animation binding at {} - no parts, no chains", species, path);
            return BodyPlan.EMPTY;
         } else {
            JsonObject rig = root.has("rig") && root.get("rig").isJsonObject() ? root.getAsJsonObject("rig") : null;
            BodyPlan plan = BodyPlan.parse(rig);

            for (String problem : plan.problems()) {
               LOGGER.warn("[BodyPlans] {}: {}", species, problem);
            }

            return plan;
         }
      } catch (Exception var7) {
         LOGGER.error("[BodyPlans] {} - failed to read {}: {}", new Object[]{species, path, var7.toString()});
         return BodyPlan.EMPTY;
      }
   }

   @Nullable
   public static JsonObject resolved(String species) {
      return read(species, null, species);
   }

   @Nullable
   private static JsonObject read(String species, @Nullable String host, String file) {
      JsonObject root = open(host, "animation_bindings/" + file + ".json");
      if (root == null) {
         return null;
      } else {
         String own = host != null ? host : SpeciesAssets.hostOfSpecies(species);
         List<String> problems = new ArrayList<>();
         JsonObject out = BindingSource.resolve(
            root, name -> open(own, "animation_bindings/templates/" + name + ".json"), () -> file.equals(species) ? model(own, species) : null, problems
         );

         for (String problem : problems) {
            LOGGER.warn("[BodyPlans] {}: {}", species, problem);
         }

         return out;
      }
   }

   @Nullable
   private static BindingSource.Model model(@Nullable String host, String species) {
      try {
         BindingSource.Model var5;
         try (InputStream in = SpeciesAssets.openFor(host, BodyPlans.class, CompiledFiles.rig(species))) {
            if (in != null) {
               return BindingSource.Model.of(RigFile.read(in.readAllBytes()).rig());
            }

            BedrockConverter.Converted converted = BedrockFiles.convert(species, path -> open(host, path));
            RigFile.Compiled rig = converted == null ? null : BedrockFiles.rig(species, converted);
            var5 = rig == null ? null : BindingSource.Model.of(rig.rig());
         }

         return var5;
      } catch (RuntimeException | IOException var8) {
         LOGGER.warn("[BodyPlans] {}: the compiled rig does not open", species);
         return null;
      }
   }

   @Nullable
   private static JsonObject open(@Nullable String host, String path) {
      try {
         JsonObject var3;
         try (InputStream in = SpeciesAssets.openFor(host, BodyPlans.class, path)) {
            if (in == null) {
               return null;
            }

            var3 = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
         }

         return var3;
      } catch (IOException var7) {
         throw new UncheckedIOException(var7);
      }
   }
}

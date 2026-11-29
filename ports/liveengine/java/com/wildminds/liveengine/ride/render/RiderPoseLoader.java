package com.wildminds.liveengine.ride.render;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import com.wildminds.liveengine.body.anim.binding.AnimSignals;
import com.wildminds.liveengine.platform.Logs;

public final class RiderPoseLoader extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get("RiderPoseLoader");

   public RiderPoseLoader() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("rider_poses"));
   }

   protected void apply(Map<Identifier, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
      Map<String, RiderPoseProfile> loaded = new HashMap<>();

      for (Entry<Identifier, JsonElement> e : objects.entrySet()) {
         String species = e.getKey().getPath();

         try {
            RiderPoseProfile profile = RiderPoseProfile.parse(e.getValue().getAsJsonObject(), name -> AnimSignals.scalarIndex(name) >= 0);

            for (String line : profile.report()) {
               LOGGER.warn("[RiderPose] {}: {}", species, line);
            }

            loaded.put(species, profile);
         } catch (RuntimeException var11) {
            LOGGER.error("[RiderPose] {}: not a rider pose file ({})", species, var11.toString());
         }
      }

      RiderPoses.set(loaded);
      LOGGER.debug("[RiderPose] Loaded {} rider profile(s): {}", loaded.size(), loaded.keySet());
   }
}

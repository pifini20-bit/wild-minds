package com.wildminds.liveengine.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.RigFile;
import com.wildminds.liveengine.anim.core.model.convert.BedrockConverter;
import com.wildminds.liveengine.anim.core.model.source.ModelSource;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.body.BedrockFiles;
import com.wildminds.liveengine.body.SpeciesAssets;

final class BedrockBodies {
   private static final Map<String, Optional<BedrockBodies.Converted>> BODIES = new ConcurrentHashMap<>();
   private static final Map<String, Optional<Model>> MODELS = new ConcurrentHashMap<>();

   private BedrockBodies() {
   }

   @Nullable
   static ModelAssets.Compiled rig(String key) {
      BedrockBodies.Converted body = body(key);
      return body == null ? null : body.compiled();
   }

   @Nullable
   static Model model(String key, Rig rig) {
      BedrockBodies.Converted body = body(key);
      return body != null && body.compiled().rig() == rig
         ? MODELS.computeIfAbsent(key, k -> Optional.ofNullable(BedrockFiles.model(k, body.model(), rig))).orElse(null)
         : null;
   }

   static void clear() {
      BODIES.clear();
      MODELS.clear();
   }

   @Nullable
   private static BedrockBodies.Converted body(String key) {
      return BODIES.computeIfAbsent(
            key,
            k -> {
               BedrockConverter.Converted converted = BedrockFiles.convert(k, BedrockBodies::read);
               RigFile.Compiled rig = converted == null ? null : BedrockFiles.rig(k, converted);
               return rig == null
                  ? Optional.empty()
                  : Optional.of(new BedrockBodies.Converted(new ModelAssets.Compiled(rig.rig(), rig.clipFile()), converted.model()));
            }
         )
         .orElse(null);
   }

   @Nullable
   private static JsonObject read(String path) {
      Optional<ResourceLocation> found = SpeciesAssets.findClient(path);
      if (found.isEmpty()) {
         return null;
      } else {
         try {
            JsonObject var3;
            try (Reader reader = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(found.get()), StandardCharsets.UTF_8)) {
               var3 = JsonParser.parseReader(reader).getAsJsonObject();
            }

            return var3;
         } catch (Exception var7) {
            return null;
         }
      }
   }

   private record Converted(ModelAssets.Compiled compiled, ModelSource model) {
   }
}

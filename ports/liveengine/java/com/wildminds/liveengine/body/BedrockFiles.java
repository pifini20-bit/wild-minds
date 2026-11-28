package com.wildminds.liveengine.body;

import com.google.gson.JsonObject;
import java.util.Map;
import java.util.function.Function;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.model.CompileReport;
import com.wildminds.liveengine.anim.core.model.FaunaCompiler;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.RigFile;
import com.wildminds.liveengine.anim.core.model.convert.BedrockConverter;
import com.wildminds.liveengine.anim.core.model.source.ModelSource;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.platform.Logs;

public final class BedrockFiles {
   private static final Logger LOGGER = Logs.get();

   private BedrockFiles() {
   }

   public static String geo(String key) {
      return "fauna/" + CompiledFiles.folder(key) + key + ".geo.json";
   }

   public static String animation(String key) {
      return "fauna/" + CompiledFiles.folder(key) + key + ".animation.json";
   }

   public static String membranes(String key) {
      return "fauna/" + CompiledFiles.folder(key) + key + ".membranes.json";
   }

   @Nullable
   public static BedrockConverter.Converted convert(String key, Function<String, JsonObject> read) {
      JsonObject geo = read.apply(geo(key));
      if (geo == null) {
         return null;
      } else {
         try {
            BedrockConverter.Converted converted = BedrockConverter.convert(key, geo, read.apply(animation(key)), read.apply(membranes(key)), Map.of());

            for (String problem : converted.problems()) {
               LOGGER.warn("[Bedrock] {}: {}", key, problem);
            }

            return converted;
         } catch (RuntimeException var6) {
            LOGGER.error("[Bedrock] {}: the geo does not convert: {}", key, var6.getMessage());
            return null;
         }
      }
   }

   @Nullable
   public static RigFile.Compiled rig(String key, BedrockConverter.Converted converted) {
      FaunaCompiler.RigResult result = FaunaCompiler.compileRig(converted.rig(), base -> null, key.hashCode());
      log(key, result.report());
      return result.compiled();
   }

   @Nullable
   public static Model model(String key, ModelSource model, Rig rig) {
      FaunaCompiler.ModelResult result = FaunaCompiler.compileModel(model, rig, key.hashCode(), 0);
      log(key, result.report());
      return result.model();
   }

   private static void log(String key, CompileReport report) {
      for (String warning : report.warnings()) {
         LOGGER.warn("[Bedrock] {}: {}", key, warning);
      }

      for (String error : report.errors()) {
         LOGGER.error("[Bedrock] {}: {}", key, error);
      }
   }
}

package com.wildminds.liveengine.anim.core.engine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import com.wildminds.liveengine.anim.core.model.CompileReport;
import com.wildminds.liveengine.anim.core.model.FaunaCompiler;
import com.wildminds.liveengine.anim.core.model.RigFile;
import com.wildminds.liveengine.anim.core.model.convert.BedrockConverter;
import com.wildminds.liveengine.anim.core.model.source.ModelSource;
import com.wildminds.liveengine.anim.core.model.source.RigSource;
import com.wildminds.liveengine.anim.core.model.source.SourceJson;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.RigReader;

public final class EngineMain {
   private EngineMain() {
   }

   public static void main(String[] args) throws IOException {
      PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
      BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

      for (String line = in.readLine(); line != null; line = in.readLine()) {
         if (!line.isBlank()) {
            JsonObject request;
            try {
               request = JsonParser.parseString(line).getAsJsonObject();
            } catch (RuntimeException var6) {
               out.println(error("not a request: " + var6.getMessage()));
               continue;
            }

            String op = request.has("op") ? request.get("op").getAsString() : "";
            if (op.equals("quit")) {
               return;
            }

            out.println(answer(op, request));
         }
      }
   }

   public static JsonObject answer(String op, JsonObject request) {
      try {
         return switch (op) {
            case "ping" -> ping();
            case "rig" -> rig(Path.of(request.get("geo").getAsString()));
            case "convert" -> convert(request);
            case "compile" -> compile(request);
            case "species" -> species(request);
            case "sources" -> sources(request);
            default -> error("no such request: " + op);
         };
      } catch (RuntimeException | IOException var4) {
         return error(var4.getClass().getSimpleName() + ": " + var4.getMessage());
      }
   }

   private static JsonObject ping() {
      JsonObject out = new JsonObject();
      out.addProperty("ok", true);
      out.addProperty("format", 2);
      Package p = EngineMain.class.getPackage();
      out.addProperty("version", p != null && p.getImplementationVersion() != null ? p.getImplementationVersion() : "dev");
      return out;
   }

   static JsonObject rig(Path geo) throws IOException {
      Rig rig;
      try (Reader reader = Files.newBufferedReader(geo, StandardCharsets.UTF_8)) {
         rig = RigReader.read(reader);
      }

      JsonObject out = new JsonObject();
      out.addProperty("ok", true);
      out.addProperty("identifier", rig.identifier());
      JsonArray bones = new JsonArray();

      for (RigBone bone : rig.bones()) {
         JsonObject b = new JsonObject();
         b.addProperty("name", bone.name());
         b.addProperty("parent", bone.parent());
         b.add("pivot", triple(bone.pivotX(), bone.pivotY(), bone.pivotZ()));
         b.add("rest", triple(bone.restX(), bone.restY(), bone.restZ()));
         b.addProperty("cubes", bone.cubes().size());
         b.addProperty("helper", bone.helper());
         bones.add(b);
      }

      out.add("bones", bones);
      JsonArray problems = new JsonArray();
      rig.problems().forEach(problems::add);
      out.add("problems", problems);
      return out;
   }

   static JsonObject convert(JsonObject request) throws IOException {
      String id = request.get("id").getAsString();
      Path out = Path.of(request.get("out").getAsString());
      Map<String, JsonObject> worn = new LinkedHashMap<>();
      if (request.has("worn")) {
         for (Entry<String, JsonElement> e : request.getAsJsonObject("worn").entrySet()) {
            worn.put(e.getKey(), json(Path.of(e.getValue().getAsString())));
         }
      }

      BedrockConverter.Converted converted = BedrockConverter.convert(
         id, json(Path.of(request.get("geo").getAsString())), optional(request, "animation"), optional(request, "membrane"), worn
      );
      long seed = seed(request);
      int mark = request.has("mark") ? request.get("mark").getAsInt() : 0;
      JsonObject answer = new JsonObject();
      JsonArray problems = new JsonArray();
      converted.problems().forEach(problems::add);
      answer.add("problems", problems);
      JsonObject reports = new JsonObject();
      FaunaCompiler.RigResult rig = FaunaCompiler.compileRig(converted.rig(), base -> null, seed);
      reports.add(id + ".frig", rig.report().toJson());
      boolean ok = rig.report().ok();
      if (ok) {
         Files.createDirectories(out);
         Files.write(out.resolve(id + ".frig"), rig.bytes());
         Rig compiled = rig.compiled().rig();
         Map<String, ModelSource> models = new LinkedHashMap<>();
         models.put(id, converted.model());
         models.putAll(converted.worn());

         for (Entry<String, ModelSource> m : models.entrySet()) {
            FaunaCompiler.ModelResult model = FaunaCompiler.compileModel(m.getValue(), compiled, seed, mark);
            reports.add(m.getKey() + ".fmdl", model.report().toJson());
            if (model.report().ok()) {
               Files.write(out.resolve(m.getKey() + ".fmdl"), model.bytes());
            }

            ok &= model.report().ok();
         }
      }

      answer.addProperty("ok", ok);
      answer.add("reports", reports);
      return answer;
   }

   static JsonObject compile(JsonObject request) throws IOException {
      Path out = Path.of(request.get("out").getAsString());
      long seed = seed(request);
      JsonObject answer = new JsonObject();
      if (!request.has("rig")) {
         ModelSource source = SourceJson.model(request.getAsJsonObject("model"));
         RigFile.Compiled rig = RigFile.read(Files.readAllBytes(Path.of(request.get("rigFile").getAsString())));
         int mark = request.has("mark") ? request.get("mark").getAsInt() : 0;
         FaunaCompiler.ModelResult result = FaunaCompiler.compileModel(source, rig.rig(), seed, mark);
         if (result.report().ok()) {
            Files.createDirectories(out);
            Files.write(out.resolve(source.id() + ".fmdl"), result.bytes());
         }

         answer.addProperty("ok", result.report().ok());
         answer.add("report", result.report().toJson());
         return answer;
      } else {
         RigSource source = SourceJson.rig(request.getAsJsonObject("rig"));
         Map<String, RigSource> bases = new HashMap<>();
         if (request.has("bases")) {
            for (Entry<String, JsonElement> e : request.getAsJsonObject("bases").entrySet()) {
               bases.put(e.getKey(), SourceJson.rig(e.getValue().getAsJsonObject()));
            }
         }

         FaunaCompiler.RigResult result = FaunaCompiler.compileRig(source, bases::get, seed);
         if (result.report().ok()) {
            Files.createDirectories(out);
            Files.write(out.resolve(source.id() + ".frig"), result.bytes());
         }

         answer.addProperty("ok", result.report().ok());
         answer.add("report", result.report().toJson());
         return answer;
      }
   }

   static JsonObject species(JsonObject request) throws IOException {
      String id = request.get("id").getAsString();
      Path out = Path.of(request.get("out").getAsString());
      JsonObject base = request.getAsJsonObject("base");
      String baseId = base.get("id").getAsString();
      BedrockConverter.Converted converted = BedrockConverter.convert(
         baseId, json(Path.of(base.get("geo").getAsString())), optional(base, "animation"), optional(base, "membrane"), Map.of()
      );
      JsonObject source = new JsonObject();
      source.addProperty("id", id);
      source.addProperty("base", baseId);

      for (String key : new String[]{"bones", "removed", "helpers", "sockets"}) {
         if (request.has(key)) {
            source.add(key, request.get(key));
         }
      }

      RigSource species = SourceJson.rig(source);
      long seed = seed(request);
      int mark = request.has("mark") ? request.get("mark").getAsInt() : 0;
      Function<String, RigSource> bases = name -> name.equals(baseId) ? converted.rig() : null;
      JsonObject answer = new JsonObject();
      JsonObject reports = new JsonObject();
      FaunaCompiler.RigResult rig = FaunaCompiler.compileRig(species, bases, seed);
      reports.add(id + ".frig", rig.report().toJson());
      boolean ok = rig.report().ok();
      if (ok) {
         Files.createDirectories(out);
         Files.write(out.resolve(id + ".frig"), rig.bytes());
         CompileReport fit = new CompileReport();
         ModelSource model = FaunaCompiler.derive(
            converted.model(), FaunaCompiler.resolve(converted.rig(), bases, fit), FaunaCompiler.resolve(species, bases, fit), id, fit
         );
         FaunaCompiler.ModelResult result = FaunaCompiler.compileModel(model, rig.compiled().rig(), seed, mark);
         fit.addAll(result.report());
         reports.add(id + ".fmdl", fit.toJson());
         if (result.report().ok()) {
            Files.write(out.resolve(id + ".fmdl"), result.bytes());
         }

         ok = result.report().ok();
      }

      answer.addProperty("ok", ok);
      answer.add("reports", reports);
      return answer;
   }

   static JsonObject sources(JsonObject request) throws IOException {
      String id = request.get("id").getAsString();
      Map<String, JsonObject> worn = new LinkedHashMap<>();
      if (request.has("worn")) {
         for (Entry<String, JsonElement> e : request.getAsJsonObject("worn").entrySet()) {
            worn.put(e.getKey(), json(Path.of(e.getValue().getAsString())));
         }
      }

      BedrockConverter.Converted converted = BedrockConverter.convert(
         id, json(Path.of(request.get("geo").getAsString())), null, optional(request, "membrane"), worn
      );
      JsonObject answer = new JsonObject();
      answer.addProperty("ok", true);
      answer.add("rig", SourceJson.rig(converted.rig()));
      answer.add("model", SourceJson.model(converted.model()));
      JsonObject models = new JsonObject();
      converted.worn().forEach((key, model) -> models.add(key, SourceJson.model(model)));
      answer.add("worn", models);
      JsonArray problems = new JsonArray();
      converted.problems().forEach(problems::add);
      answer.add("problems", problems);
      return answer;
   }

   private static long seed(JsonObject request) {
      return request.has("seed") ? request.get("seed").getAsLong() : new SecureRandom().nextLong();
   }

   private static JsonObject json(Path path) throws IOException {
      JsonObject var2;
      try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
         var2 = JsonParser.parseReader(reader).getAsJsonObject();
      }

      return var2;
   }

   private static JsonObject optional(JsonObject request, String key) throws IOException {
      if (request.has(key) && !request.get(key).isJsonNull()) {
         Path path = Path.of(request.get(key).getAsString());
         return Files.exists(path) ? json(path) : null;
      } else {
         return null;
      }
   }

   private static JsonArray triple(float x, float y, float z) {
      JsonArray a = new JsonArray();
      a.add(x);
      a.add(y);
      a.add(z);
      return a;
   }

   public static JsonObject error(String message) {
      JsonObject out = new JsonObject();
      out.addProperty("ok", false);
      out.addProperty("error", message);
      return out;
   }
}

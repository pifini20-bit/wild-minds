package com.wildminds.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wildminds.Config;
import com.wildminds.WildMinds;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.jspecify.annotations.Nullable;

/**
 * A language model on this computer (Ollama, or a server with the OpenAI chat API: LM Studio, llama.cpp, KoboldCpp),
 * asked for villagers' answers. Its state: whether the server answers, whether the model is there (Ollama downloads it
 * when it is not, if allowed, its progress followed), and, when it failed lately, a minute's rest before trying again.
 * All requests run off the game's thread.
 */
public final class LocalModel {
   /** Where things stand. */
   public enum State {
      OFF, UNKNOWN, UNREACHABLE, NO_MODEL, DOWNLOADING, READY
   }

   /** One message of a conversation: "system", "user" or "assistant". */
   public record Line(String role, String content) {
   }

   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).version(HttpClient.Version.HTTP_1_1).build();
   private static volatile State state = State.UNKNOWN;
   private static volatile long checkedAt;
   private static volatile String progress = "";
   private static volatile boolean pulling;
   private static volatile long restUntil;

   private LocalModel() {
   }

   static Config.Ai cfg() {
      return Config.get.ai;
   }

   static boolean ollama() {
      return "ollama".equalsIgnoreCase(cfg().provider);
   }

   static String base() {
      String u = cfg().url.trim();
      return u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
   }

   public static State state() {
      if ("off".equalsIgnoreCase(cfg().provider)) {
         return State.OFF;
      }

      if (System.currentTimeMillis() - checkedAt > 30_000L && !pulling) {
         check();
      }

      return state;
   }

   /** Whether to ask it now (ready, and not resting after a failure). */
   public static boolean usable() {
      return state() == State.READY && System.currentTimeMillis() > restUntil;
   }

   /** The download's progress ("43%"), while it downloads. */
   public static String progress() {
      return progress;
   }

   /** The settings changed: look again. */
   public static void reset() {
      state = State.UNKNOWN;
      checkedAt = 0L;
      restUntil = 0L;
   }

   /** Looks (in the background) whether the server answers and has the model; downloads it if allowed. */
   public static void check() {
      checkedAt = System.currentTimeMillis();
      if ("off".equalsIgnoreCase(cfg().provider)) {
         state = State.OFF;
         return;
      }

      String model = cfg().model;
      HttpRequest.Builder get = HttpRequest.newBuilder(URI.create(base() + (ollama() ? "/api/tags" : "/v1/models"))).timeout(Duration.ofSeconds(5)).GET();
      if (!cfg().apiKey.isBlank()) {
         get.header("Authorization", "Bearer " + cfg().apiKey.trim());
      }

      HttpRequest req = get.build();
      HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
         if (err != null || res.statusCode() >= 400) {
            state = State.UNREACHABLE;
            return;
         }

         if (!ollama()) {
            // (an OpenAI-style server serves the model it was started with)
            state = State.READY;
            return;
         }

         boolean has = false;
         try {
            for (JsonElement m : JsonParser.parseString(res.body()).getAsJsonObject().getAsJsonArray("models")) {
               String name = m.getAsJsonObject().get("name").getAsString();
               has |= name.equals(model) || name.equals(model + ":latest");
            }
         } catch (RuntimeException e) {
            // (an answer it cannot read: as if it had none)
         }

         if (has) {
            state = State.READY;
         } else if (cfg().autoDownload) {
            pull();
         } else {
            state = State.NO_MODEL;
         }
      });
   }

   /** Ollama: downloads the model (its progress followed); ready when done. */
   public static synchronized void pull() {
      if (pulling || !ollama()) {
         return;
      }

      pulling = true;
      state = State.DOWNLOADING;
      progress = "0%";
      String model = cfg().model;
      WildMinds.LOGGER.info("Wild Minds: downloading the villagers' model {} with Ollama", model);
      JsonObject body = new JsonObject();
      body.addProperty("model", model);
      body.addProperty("stream", true);
      HttpRequest req = HttpRequest.newBuilder(URI.create(base() + "/api/pull")).timeout(Duration.ofHours(2))
         .POST(HttpRequest.BodyPublishers.ofString(body.toString())).header("Content-Type", "application/json").build();
      HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofLines()).whenComplete((res, err) -> {
         boolean ok = false;
         if (err == null && res.statusCode() < 400) {
            try {
               for (String line : (Iterable<String>)res.body()::iterator) {
                  JsonObject o = JsonParser.parseString(line).getAsJsonObject();
                  if (o.has("error")) {
                     WildMinds.LOGGER.warn("Wild Minds: Ollama could not download {}: {}", model, o.get("error").getAsString());
                     break;
                  }

                  if (o.has("total") && o.has("completed") && o.get("total").getAsLong() > 0L) {
                     progress = (100L * o.get("completed").getAsLong() / o.get("total").getAsLong()) + "%";
                  }

                  if (o.has("status") && "success".equals(o.get("status").getAsString())) {
                     ok = true;
                  }
               }
            } catch (RuntimeException e) {
               WildMinds.LOGGER.warn("Wild Minds: the download of {} broke off: {}", model, e.toString());
            }
         }

         pulling = false;
         state = ok ? State.READY : State.NO_MODEL;
         progress = "";
         checkedAt = System.currentTimeMillis();
         if (ok) {
            WildMinds.LOGGER.info("Wild Minds: the villagers' model {} is ready", model);
         }
      });
   }

   /** Asks the model to go on with {@code lines} (the first a system line); its answer's text, or null if none came. */
   public static CompletableFuture<@Nullable String> chat(List<Line> lines) {
      return chat(lines, Math.max(32, cfg().maxWords * 3), false, cfg().timeoutSeconds);
   }

   /**
    * The same, its answer at most {@code tokens} long; {@code json}: it is to answer with a JSON object (Ollama is told
    * so; other servers are only asked, in the lines); waited for {@code seconds} at most (no one is waiting on the world's
    * tellings, so they may take longer than a villager's answer).
    */
   public static CompletableFuture<@Nullable String> chat(List<Line> lines, int tokens, boolean json, int seconds) {
      JsonArray messages = new JsonArray();
      for (Line l : lines) {
         JsonObject m = new JsonObject();
         m.addProperty("role", l.role());
         m.addProperty("content", l.content());
         messages.add(m);
      }

      JsonObject body = new JsonObject();
      body.addProperty("model", cfg().model);
      body.add("messages", messages);
      body.addProperty("stream", false);
      if (ollama() && json) {
         body.addProperty("format", "json");
      }

      if (ollama()) {
         JsonObject options = new JsonObject();
         options.addProperty("temperature", cfg().temperature);
         options.addProperty("num_predict", tokens);
         body.add("options", options);
         // (kept loaded a while: the next answer comes quickly)
         body.addProperty("keep_alive", "15m");
      } else {
         body.addProperty("temperature", cfg().temperature);
         body.addProperty("max_tokens", tokens);
      }

      HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base() + (ollama() ? "/api/chat" : "/v1/chat/completions")))
         .timeout(Duration.ofSeconds(Math.max(5, seconds))).header("Content-Type", "application/json")
         .POST(HttpRequest.BodyPublishers.ofString(body.toString()));
      if (!cfg().apiKey.isBlank()) {
         b.header("Authorization", "Bearer " + cfg().apiKey.trim());
      }

      HttpRequest req = b.build();
      return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).handle((res, err) -> {
         if (err != null || res.statusCode() >= 400) {
            // resting a minute before asking again; looked at afresh then
            restUntil = System.currentTimeMillis() + 60_000L;
            checkedAt = 0L;
            if (err == null) {
               WildMinds.LOGGER.warn("Wild Minds: the model server answered {}: {}", res.statusCode(), res.body().length() > 300 ? res.body().substring(0, 300) : res.body());
            }

            return null;
         }

         try {
            JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
            if (o.has("message")) {
               return o.getAsJsonObject("message").get("content").getAsString();
            }

            return o.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message").get("content").getAsString();
         } catch (RuntimeException e) {
            return null;
         }
      });
   }
}

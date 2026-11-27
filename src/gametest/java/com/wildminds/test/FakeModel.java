package com.wildminds.test;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A stand-in for a local language model server (as Ollama, or an OpenAI-style server, answer), on this machine: it
 * answers each path with what it is given, and keeps every request's body and key header.
 */
final class FakeModel implements AutoCloseable {
   final HttpServer server;
   final Map<String, String> answers = new ConcurrentHashMap<>();
   final List<String> bodies = new CopyOnWriteArrayList<>();
   final List<String> paths = new CopyOnWriteArrayList<>();
   final List<String> keys = new CopyOnWriteArrayList<>();

   FakeModel() throws IOException {
      this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      this.server.createContext("/", exchange -> {
         String path = exchange.getRequestURI().getPath();
         String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
         this.paths.add(path);
         this.bodies.add(body);
         String key = exchange.getRequestHeaders().getFirst("Authorization");
         if (key != null) {
            this.keys.add(key);
         }

         String answer = this.answers.get(path);
         byte[] out = (answer == null ? "{\"error\":\"not here\"}" : answer).getBytes(StandardCharsets.UTF_8);
         exchange.getResponseHeaders().add("Content-Type", "application/json");
         exchange.sendResponseHeaders(answer == null ? 404 : 200, out.length);
         try (OutputStream o = exchange.getResponseBody()) {
            o.write(out);
         }
      });
      this.server.start();
   }

   String url() {
      return "http://127.0.0.1:" + this.server.getAddress().getPort();
   }

   @Override
   public void close() {
      this.server.stop(0);
   }
}

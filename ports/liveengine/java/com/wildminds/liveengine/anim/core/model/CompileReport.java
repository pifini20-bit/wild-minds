package com.wildminds.liveengine.anim.core.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CompileReport {
   private final Map<String, Integer> counts = new LinkedHashMap<>();
   private final List<String> warnings = new ArrayList<>();
   private final List<String> errors = new ArrayList<>();
   private final Map<String, List<String>> dropped = new LinkedHashMap<>();

   public void count(String what, int n) {
      this.counts.merge(what, n, Integer::sum);
   }

   public void warn(String what) {
      this.warnings.add(what);
   }

   public void error(String what) {
      this.errors.add(what);
   }

   public void dropped(String clip, String bone) {
      this.dropped.computeIfAbsent(clip, c -> new ArrayList<>()).add(bone);
   }

   public boolean ok() {
      return this.errors.isEmpty();
   }

   public Map<String, Integer> counts() {
      return this.counts;
   }

   public List<String> warnings() {
      return this.warnings;
   }

   public List<String> errors() {
      return this.errors;
   }

   public Map<String, List<String>> droppedTracks() {
      return this.dropped;
   }

   public void addAll(CompileReport other) {
      other.counts.forEach(this::count);
      this.warnings.addAll(other.warnings);
      this.errors.addAll(other.errors);
      other.dropped.forEach((clip, bones) -> this.dropped.computeIfAbsent(clip, c -> new ArrayList<>()).addAll(bones));
   }

   public String summary() {
      StringBuilder out = new StringBuilder();
      this.counts.forEach((k, v) -> out.append(out.length() == 0 ? "" : ", ").append(v).append(' ').append(k));
      out.append(out.length() == 0 ? "" : ", ").append(this.warnings.size()).append(" warnings, ").append(this.errors.size()).append(" errors");
      return out.toString();
   }

   public JsonObject toJson() {
      JsonObject out = new JsonObject();
      JsonObject c = new JsonObject();
      this.counts.forEach(c::addProperty);
      out.add("counts", c);
      JsonArray w = new JsonArray();
      this.warnings.forEach(w::add);
      out.add("warnings", w);
      JsonArray e = new JsonArray();
      this.errors.forEach(e::add);
      out.add("errors", e);
      JsonObject d = new JsonObject();
      this.dropped.forEach((clip, bones) -> {
         JsonArray a = new JsonArray();
         bones.forEach(a::add);
         d.add(clip, a);
      });
      out.add("dropped", d);
      return out;
   }
}

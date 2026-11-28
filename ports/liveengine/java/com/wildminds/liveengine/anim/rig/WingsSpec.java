package com.wildminds.liveengine.anim.rig;

import com.google.gson.JsonObject;

public record WingsSpec(String diveLayer) {
   public static final WingsSpec EMPTY = new WingsSpec(null);

   public static WingsSpec parse(JsonObject json) {
      if (json == null) {
         return EMPTY;
      } else {
         String layer = json.has("dive_layer") && !json.get("dive_layer").isJsonNull() ? json.get("dive_layer").getAsString() : null;
         return new WingsSpec(layer);
      }
   }
}

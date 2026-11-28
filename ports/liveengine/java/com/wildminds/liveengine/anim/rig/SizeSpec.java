package com.wildminds.liveengine.anim.rig;

import com.google.gson.JsonObject;

public record SizeSpec(float multiplier) {
   public static final SizeSpec DEFAULT = new SizeSpec(1.0F);

   public static SizeSpec parse(JsonObject json) {
      return json == null
         ? DEFAULT
         : new SizeSpec(json.has("multiplier") && json.get("multiplier").isJsonPrimitive() ? json.get("multiplier").getAsFloat() : DEFAULT.multiplier);
   }
}

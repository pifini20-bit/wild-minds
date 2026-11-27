package com.wildminds.port.forge.common.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/** 1.20.1 ingredient JSON ({@code {"item": x}}, {@code {"tag": t}}, lists of those) as 26.2's ({@code "x"}, {@code "#t"}, lists). */
public final class LegacyIngredients {
    public static JsonElement toModern(JsonElement json) {
        if (json.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement e : json.getAsJsonArray()) out.add(toModern(e));
            return out;
        }
        if (json.isJsonObject()) {
            JsonObject o = json.getAsJsonObject();
            if (o.has("item")) return o.get("item");
            if (o.has("tag")) return new JsonPrimitive("#" + o.get("tag").getAsString());
        }
        return json;
    }

    public static JsonElement toLegacy(JsonElement json) {
        if (json.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement e : json.getAsJsonArray()) out.add(toLegacy(e));
            return out;
        }
        if (json.isJsonPrimitive()) {
            String s = json.getAsString();
            JsonObject o = new JsonObject();
            if (s.startsWith("#")) o.addProperty("tag", s.substring(1));
            else o.addProperty("item", s);
            return o;
        }
        return json;
    }

    private LegacyIngredients() {}
}
